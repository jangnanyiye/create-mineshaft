package com.jangnanyiye.createmineshaft.mining;

/** The reason a mine is or is not currently removing ore. */
public enum MineStatus {
    NO_POWER("no_power"),
    OVERSTRESSED("overstressed"),
    SEARCHING("searching"),
    LOADING("loading"),
    NO_VEIN("no_vein"),
    NO_FILLER("no_filler"),
    BUFFER_FULL("buffer_full"),
    MINING("mining"),
    REGION_DONE("region_done");

    private final String key;

    MineStatus(String key) {
        this.key = key;
    }

    public String translationKey() {
        return "gui.create_mineshaft.status." + key;
    }

    public static MineStatus byOrdinal(int ordinal) {
        MineStatus[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : SEARCHING;
    }
}
