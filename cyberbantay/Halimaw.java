package cyberbantay;

/**
 * HALIMAW - the six creatures that attack the dorm.
 *
 * Each halimaw is a REAL cyberattack wearing the name of a creature from Philippine folklore:
 *   Tikbalink       = Phishing       (tikbalang + link)
 *   Kapreforce      = Brute force    (kapre + force)
 *   Manananggalware = Malware        (manananggal + malware)
 *   Mangkukulock    = Ransomware     (mangkukulam + lock)
 *   SQLigbin        = SQL injection  (SQL + sigbin)
 *   DDoSwende       = DDoS           (DDoS + duwende)
 *
 * Each one knows: which kind of device it attacks, which defense weakens it and its price,
 * which fix is correct, what its message says, and the descriptions shown in the Halimaw Guide.
 * Keeping all of this in one enum means every rule about a halimaw is in one place.
 *
 * An enum is a fixed list of objects. Each value below calls the constructor with its own data.
 */
public enum Halimaw {
    // Each value: name, real attack, device it attacks, correct fix, defense, defense price,
    //             then what its message says, its description, and what its defense does.
    TIKBALINK("Tikbalink", "Phishing", Gadget.class, Fix.CHANGE_PASSWORDS, "Training", 600,
            "send fake free-load links to every phone in the dorm",
            "Like the tikbalang that leads travelers astray, it sends fake links and messages "
                    + "that trick you into typing your password on a fake page.",
            "Teaches you and your dormmates to spot fake links."),
    KAPREFORCE("Kapreforce", "Brute force", Router.class, Fix.CHANGE_PASSWORDS, "MFA", 800,
            "guess the password of the dorm Wi-Fi router",
            "A giant that never gets tired. It tries thousands of passwords, one after another, "
                    + "until one works.",
            "Multi-factor authentication: a second code on top of the password."),
    MANANANGGALWARE("Manananggalware", "Malware", Gadget.class, Fix.ISOLATE, "Antivirus", 700,
            "plant a worm on the gadgets in the dorm",
            "A harmful program hidden inside a download. Like the manananggal, "
                    + "it flies from one gadget to the next.",
            "Scans your devices for harmful programs and removes them."),
    MANGKUKULOCK("Mangkukulock", "Ransomware", Laptop.class, Fix.RESTORE, "Backups", 1_000,
            "lock the files on the new student's laptop and ask for a ransom",
            "A curse that locks every file on your laptop and asks for money to unlock them.",
            "Copies of your files on a flash drive or the cloud, so a locked file is not lost."),
    SQLIGBIN("SQLigbin", "SQL injection", Laptop.class, Fix.PATCH, "Patching", 900,
            "sneak into the database on the new student's laptop through its login form",
            "Like the sigbin that slips in unseen, it types database commands into a login form "
                    + "to read data it should never see.",
            "Installs updates that close the holes attackers use."),
    DDOSWENDE("DDoSwende", "DDoS", Router.class, Fix.BLOCK_TRAFFIC, "Firewall", 1_200,
            "flood the dorm Wi-Fi until it goes down",
            "Thousands of tiny duwende rush the Wi-Fi at the same time until nobody can get online.",
            "Checks everything coming into the Wi-Fi and blocks floods.");

    private final String name;                    // creature name, e.g. "Manananggalware"
    private final String attack;                  // the real attack, e.g. "Malware"
    private final Class<? extends Device> target; // the KIND of device it attacks: Router, Laptop or Gadget
    private final Fix fix;                        // the one correct fix
    private final String defense;                 // the defense that weakens it, e.g. "Antivirus"
    private final int price;                      // price of that defense in pesos
    private final String intel;                   // what its coded message says it will do
    private final String description;             // shown in the Halimaw Guide
    private final String defenseInfo;             // what the defense does, shown in the guide

    Halimaw(String name, String attack, Class<? extends Device> target, Fix fix, String defense, int price,
            String intel, String description, String defenseInfo) {
        // Enum constructors are private: only the six values above can ever exist.
        this.name = name;
        this.attack = attack;
        this.target = target;
        this.fix = fix;
        this.defense = defense;
        this.price = price;
        this.intel = intel;
        this.description = description;
        this.defenseInfo = defenseInfo;
    }

    /** The creature's name, e.g. "Manananggalware". */
    public String getName() {
        return name;
    }

    /** The real cyberattack it stands for, e.g. "Malware". */
    public String getAttack() {
        return attack;
    }

    /**
     * The kind of device it attacks, as a Class object (Router.class, Laptop.class or Gadget.class).
     * Dorm uses target.isInstance(device) to find the devices this halimaw can attack.
     */
    public Class<? extends Device> getTarget() {
        return target;
    }

    /** The one fix that works against this halimaw. */
    public Fix getFix() {
        return fix;
    }

    /** The defense that weakens it, e.g. "Antivirus". */
    public String getDefense() {
        return defense;
    }

    /** Price of its defense, in pesos. */
    public int getPrice() {
        return price;
    }

    /** What the halimaw plans to do; used in its coded message. */
    public String getIntel() {
        return intel;
    }

    /** The folklore-style description shown in the Halimaw Guide. */
    public String getDescription() {
        return description;
    }

    /** What its defense does, shown in the Halimaw Guide. */
    public String getDefenseInfo() {
        return defenseInfo;
    }
}
