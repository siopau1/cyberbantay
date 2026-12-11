package cyberbantay;

/**
 * FIX - the five ways to fix a device after a halimaw gets in.
 *
 * An enum is a type with a fixed list of values. Here every value also carries a label
 * that the menu shows. Each Halimaw knows which ONE of these fixes is correct for it.
 */
public enum Fix {
    ISOLATE("Isolate the device"),         // disconnect it so malware cannot spread
    RESTORE("Restore from backup"),        // bring back locked files from a backup copy
    CHANGE_PASSWORDS("Change passwords"),  // the attacker knows the password, so change it
    PATCH("Patch (update) it"),            // install the update that closes the hole
    BLOCK_TRAFFIC("Block the traffic");    // stop the flood of fake traffic

    private final String label;

    Fix(String label) {
        this.label = label;
    }

    /** The text shown in the menu, e.g. "Change passwords". */
    public String getLabel() {
        return label;
    }
}
