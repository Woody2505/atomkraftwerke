package dev.dcgn.atomkraftwerke.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GermanFormatTest {
	@Test
	void formatsWithDecimalCommaAndThousands() {
		assertEquals("2 970,4", GermanFormat.number(2970.42, 1));
		assertEquals("155,0", GermanFormat.number(155, 1));
		assertEquals("1 234 567", GermanFormat.number(1234567, 0));
		assertEquals("0,33", GermanFormat.number(0.333, 2));
		assertEquals("−12,5", GermanFormat.number(-12.5, 1));
		assertEquals("0,0", GermanFormat.number(-0.01, 1));
	}

	@Test
	void formatsDuration() {
		assertEquals("1:02:03", GermanFormat.duration(3723.9));
		assertEquals("0:00:00", GermanFormat.duration(-5));
	}
}
