package dev.dcgn.atomkraftwerke.simulation;

/** Ringpuffer für Trendkurven, abgetastet mit 1 Hz Simulationszeit. */
public final class TrendHistory {
	private final float[] data;
	private int start;
	private int size;

	public TrendHistory(int capacity) {
		data = new float[capacity];
	}

	public void add(float value) {
		if (size < data.length) {
			data[(start + size) % data.length] = value;
			size++;
		} else {
			data[start] = value;
			start = (start + 1) % data.length;
		}
	}

	public int size() {
		return size;
	}

	public int capacity() {
		return data.length;
	}

	/** Wert i, 0 = ältester. */
	public float get(int i) {
		return data[(start + i) % data.length];
	}

	public void clear() {
		start = 0;
		size = 0;
	}

	public float[] toArray() {
		float[] out = new float[size];
		for (int i = 0; i < size; i++) {
			out[i] = get(i);
		}
		return out;
	}
}
