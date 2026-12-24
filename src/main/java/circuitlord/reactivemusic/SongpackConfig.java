package circuitlord.reactivemusic;

import circuitlord.reactivemusic.config.MusicDelayLength;
import circuitlord.reactivemusic.config.MusicSwitchSpeed;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class SongpackConfig {

    public String name;
    public String version = "";
    public String author = "";
    public String description = "";

    public String credits = "";

    public MusicDelayLength musicDelayLength = MusicDelayLength.NORMAL;

    public MusicSwitchSpeed musicSwitchSpeed = MusicSwitchSpeed.NORMAL;

    // pairs of songs that are versions of each other, we crossfade between them instead of switching songs
    public Map<String, String> syncedTracks = new HashMap<>();

    public SongpackEntry[] entries;


}


