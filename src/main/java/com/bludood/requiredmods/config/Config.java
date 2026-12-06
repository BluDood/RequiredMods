package com.bludood.requiredmods.config;

public class Config {
    public enum Mode {
        ALLOW,
        DENY,
        STRICT
    }

    public boolean enabled = true;
    public Mode mode = Mode.STRICT;

    public String[] allowMods = new String[0];
    public String[] denyMods = new String[0];
    public String[] requiredMods = new String[0];
    public boolean allowExtraMods = true;
    public boolean allowIncorrectMods = false;
    public boolean kickWithoutMod = true;
    public boolean matchServerVersions = true;
    public String[] ignoreVersionMods = new String[0];
    public String packVersion = "";
}
