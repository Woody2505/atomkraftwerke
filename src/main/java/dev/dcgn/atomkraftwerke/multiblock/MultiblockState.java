package dev.dcgn.atomkraftwerke.multiblock;

/** Zustand einer Multiblock-Maschine (siehe docs/project.md, Abschnitt 11.4). */
public enum MultiblockState {
	INCOMPLETE("unvollständig"),
	FORMED("gebildet"),
	INVALID("beschädigt");

	private final String germanName;

	MultiblockState(String germanName) {
		this.germanName = germanName;
	}

	public String germanName() {
		return germanName;
	}
}
