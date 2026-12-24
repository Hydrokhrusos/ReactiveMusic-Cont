package circuitlord.reactivemusic;

import circuitlord.reactivemusic.entries.RMRuntimeEntry;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SongpackZip {

    public SongpackConfig config;


    public List<RMRuntimeEntry> runtimeEntries;

    // the valid syncedTracks pairs from the config, in both directions
    public Map<String, String> syncedPartners = new HashMap<>();


    public Path path;

    public String errorString = "";
    public boolean blockLoading = false;

    // backwards compat
    public boolean convertBiomeToBiomeTag = false;

    public boolean isv05OldSongpack = false;

    public boolean embedded = false;

}
