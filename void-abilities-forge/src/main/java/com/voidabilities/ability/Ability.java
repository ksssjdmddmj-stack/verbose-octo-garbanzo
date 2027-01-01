package com.voidabilities.ability;

/** Every power on the Void Scepter. Sneak + right-click cycles through them. */
public enum Ability {
	BLACK_HOLE("Black Hole Creation [NULL]", 20 * 20),
	TRANSMUTE_FLESH("Transmutation: Flesh", 20 * 3),
	TRANSMUTE_COPY("Transmutation: Copy", 20 * 2),
	TRANSMUTE_REPAIR("Transmutation: Repair", 20 * 3),
	TRANSMUTE_DISMANTLE("Transmutation: Dismantle", 20 * 2),
	TRANSMUTE_ROTATE("Transmutation: Rotate", 10),
	METAMORPHOSIS("Eldritch Metamorphosis", 20 * 45),
	POSSESSION("Possession & Callback Ping", 20),
	HOLOGRAM("Holographic Projection", 20 * 8);

	public final String label;
	public final int cooldownTicks;

	Ability(String label, int cooldownTicks) {
		this.label = label;
		this.cooldownTicks = cooldownTicks;
	}

	public Ability next() {
		Ability[] all = values();
		return all[(ordinal() + 1) % all.length];
	}
}
