package circuitlord.reactivemusic;

import rm_javazoom.jl.decoder.Bitstream;
import rm_javazoom.jl.decoder.Decoder;
import rm_javazoom.jl.decoder.Header;
import rm_javazoom.jl.decoder.JavaLayerException;
import rm_javazoom.jl.decoder.SampleBuffer;
import rm_javazoom.jl.player.JavaSoundAudioDevice;

/**
 * Audio device that plays a song together with its synced partner.
 * <p>
 * The player writes the song it started with to this device, and for every sample written we decode the matching sample
 * of the partner and crossfade to whichever one should be heard. Both always advance together, so they can't drift apart.
 */
public class SyncedTrackAudioDevice extends JavaSoundAudioDevice {

	public static final float CROSSFADE_SECONDS = 1.0f;

	private final MusicPackResource partnerResource;
	private final Bitstream partnerStream;
	private final Decoder partnerDecoder = new Decoder();

	// the most recently decoded frame of the partner
	private SampleBuffer partnerBuffer = null;
	private int partnerPos = 0;

	private boolean partnerEnded = false;

	// 0 = only the song we started with, 1 = only the partner, negative = nothing played yet
	private float partnerMix = -1f;

	public SyncedTrackAudioDevice(MusicPackResource partnerResource) {
		this.partnerResource = partnerResource;
		this.partnerStream = new Bitstream(partnerResource.inputStream);
	}

	@Override
	protected void writeImpl(short[] samples, int offs, int len) throws JavaLayerException {
		mix(samples, offs, len, getDecoder().getOutputChannels(), getDecoder().getOutputFrequency(), PlayerThread.syncedTrackAudible);
		super.writeImpl(samples, offs, len);
	}

	@Override
	protected void closeImpl() {
		super.closeImpl();

		try {
			partnerStream.close();
			partnerResource.close();
		} catch (Exception e) {
			ReactiveMusic.LOGGER.error("Failed to close synced track " + e.getMessage());
		}
	}

	/**
	 * Mixes the partner into the given (interleaved) samples of the started song, in place.
	 */
	void mix(short[] samples, int offs, int len, int channels, int sampleRate, boolean partnerAudible) {

		float step = 1f / (sampleRate * CROSSFADE_SECONDS);

		for (int i = offs; i + channels <= offs + len; i += channels) {

			boolean hasPartnerSample = preparePartnerSample();

			// if the partner ran out early, go back to the song we started with
			float targetMix = partnerAudible && hasPartnerSample ? 1f : 0f;

			// don't crossfade at the start of the song, begin directly with the right one
			partnerMix = partnerMix < 0 ? targetMix : MyMath.lerpConstant(partnerMix, targetMix, step);

			for (int channel = 0; channel < channels; channel++) {
				float partnerSample = hasPartnerSample ? getPartnerSample(channel, channels) : 0f;
				samples[i + channel] = (short) Math.round(samples[i + channel] * (1f - partnerMix) + partnerSample * partnerMix);
			}

			if (hasPartnerSample)
				partnerPos += partnerBuffer.getChannelCount();
		}
	}

	private float getPartnerSample(int channel, int channels) {
		short[] buffer = partnerBuffer.getBuffer();
		int partnerChannels = partnerBuffer.getChannelCount();

		if (partnerChannels == channels)
			return buffer[partnerPos + channel];

		// mono partner, stereo song
		if (partnerChannels == 1)
			return buffer[partnerPos];

		// stereo partner, mono song
		return (buffer[partnerPos] + buffer[partnerPos + 1]) / 2f;
	}

	/**
	 * Makes sure there's a decoded partner sample at partnerPos, returns false if the partner is over.
	 */
	private boolean preparePartnerSample() {

		while (!partnerEnded && (partnerBuffer == null || partnerPos >= partnerBuffer.getBufferLength())) {
			try {
				Header header = partnerStream.readFrame();

				if (header == null) {
					partnerEnded = true;
					break;
				}

				partnerBuffer = (SampleBuffer) partnerDecoder.decodeFrame(header, partnerStream);
				partnerPos = 0;
				partnerStream.closeFrame();
			} catch (JavaLayerException | RuntimeException e) {
				ReactiveMusic.LOGGER.error("Failed decoding synced track, ignoring the rest of it: " + e);
				partnerEnded = true;
			}
		}

		return !partnerEnded;
	}

}
