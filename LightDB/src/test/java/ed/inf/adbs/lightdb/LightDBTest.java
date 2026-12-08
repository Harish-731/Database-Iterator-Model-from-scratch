package ed.inf.adbs.lightdb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Unit tests for LightDB.
 */
public class LightDBTest {
	
	/**
	 * Rigorous Test :-)
	 */
	@Test
	public void shouldAnswerWithTrue() {
		assertTrue(true);
	}

	@Test
	public void testExecuteQuery() throws IOException {
		String db = "samples/db";
		for (int i = 11; i <= 11; i++) {
			String input = "samples/input/query" + i + ".sql";
			String output = "samples/output/query" + i + ".csv";
			String expectedOutput = "samples/expected_output/query" + i + ".csv";

			LightDB.executeQuery(db, input, output);

			String actualOutput = new String(Files.readAllBytes(Paths.get(output)));
			String expected = new String(Files.readAllBytes(Paths.get(expectedOutput)));

			if (!expected.trim().equals(actualOutput.trim())) {
				System.out.println("Failed at input" + i);
				System.out.println("Expected output: \n" + expected.trim());
				System.out.println("Actual output: \n" + actualOutput.trim());
			}

			assertEquals(expected.trim(), actualOutput.trim());
		}
	}
}
