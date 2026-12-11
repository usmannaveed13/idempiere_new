package com.lesco.process.process.cu;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.logging.Level;

import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

import com.lesco.process.process.cm.CmWebFile;

/**
 * Port of Compiere <code>org.compiere.cs.plc_cls_fnc_csvfile</code> (Compiere.jar, decompiled) for the button Import CSV
 * (AD_Process 1002854) of window "Self Purchase Meter Import" (1001215, table SELFPURCHASEMETERIMP). The work was done by
 * <code>org.compiere.cs.CSVReportService.importCSVToOracle</code>:
 * <ul>
 * <li>the user picks a CSV file; the first line (header) is skipped</li>
 * <li>each line with at least 8 comma-separated fields: NOC, customer name, CNIC, cell no, meter no, IMEI no, subdivision, remarks</li>
 * <li>a line whose meter no is already in TBL_SELFPURCHASEMETERS is skipped (counted as duplicate); the others are inserted with
 * DOC_ID_REF = 0 and STATUS = 0, each on its own (auto-commit, as Compiere's executeQuery_withNoquery)</li>
 * <li>message "Import Completed. / import records: N / Skipped (Duplicate METERNO): M"</li>
 * </ul>
 * Other process IDs of the old class (1002828 generateCSV, a different menu) are not ported: the button returns "" as Compiere did for
 * an unknown process ID.
 * <p>
 * Differences to Compiere (UI converted / documented fix):
 * <ul>
 * <li>JFileChooser = browser upload ({@link CmWebFile#upload(String)}); "No file selected." when the upload is cancelled</li>
 * <li>values are bind variables (Compiere pasted them into the SQL text with ' doubled; the same text is stored)</li>
 * <li>Compiere counted a row as imported even when its INSERT failed (e.g. a value longer than the column); here only rows that were
 * really inserted are counted, and a line "Failed: N (see server log)" is added when some rows could not be inserted</li>
 * </ul>
 * No table or Application Dictionary change is needed.
 */
public class SelfPurchaseMeterImport extends SvrProcess {

	public static final int PROCESS_IMPORT_CSV = 1002854;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		if (getProcessInfo().getAD_Process_ID() != PROCESS_IMPORT_CSV)
			return ""; // Compiere: 1002828 generateCSV belongs to another menu; any other ID returned ""
		CmWebFile.begin(getProcessInfo());
		try {
			return importCSVToOracle();
		} finally {
			CmWebFile.end();
		}
	}

	/** was CSVReportService.importCSVToOracle */
	private String importCSVToOracle() throws Exception {
		File file = CmWebFile.upload("Self Purchase Meter Import: select the CSV file");
		if (file == null)
			return "No file selected.";
		int insertCount = 0, skipCount = 0, failCount = 0;
		try (BufferedReader br = new BufferedReader(new FileReader(file))) {
			br.readLine(); // header
			String line;
			while ((line = br.readLine()) != null) {
				String[] data = line.split(",", -1);
				if (data.length < 8)
					continue;
				String meterNo = safe(data[4]);
				if (isMeterExists(meterNo)) {
					skipCount++;
					continue;
				}
				try {
					DB.executeUpdateEx("INSERT INTO TBL_SELFPURCHASEMETERS (NOC, CUSTOMERNAME, CNICNO, CELL_NO, METERNO, IMEINO, SUBDIVISION, REMARKS,"
							+ " DOC_ID_REF, STATUS) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, 0)",
							new Object[] { safe1(data[0]), safe1(data[1]), safe1(data[2]), safe(data[3]), meterNo, safe1(data[5]), safe1(data[6]),
									safe1(data[7]) }, null);
					insertCount++;
				} catch (Exception e) { // Compiere: executeQuery_withNoquery printed the error and the row was still counted
					failCount++;
					log.log(Level.WARNING, "Self purchase meter not inserted, meter no " + meterNo + ": " + e.getMessage());
				}
			}
		}
		return "Import Completed.\nimport records: " + insertCount + "\n" + "Skipped (Duplicate METERNO): " + skipCount
				+ (failCount > 0 ? "\nFailed: " + failCount + " (see server log)" : "");
	}

	/** was safe: trimmed (Compiere also doubled ' for its SQL text; a bind variable keeps the value as it is) */
	private static String safe(String val) {
		return val == null ? "" : val.trim();
	}

	/** was safe1: trimmed, one leading ' removed (Excel text marker) */
	private static String safe1(String val) {
		if (val == null)
			return "";
		val = val.trim();
		if (val.startsWith("'"))
			val = val.substring(1);
		return val;
	}

	/** was isMeterExists */
	private static boolean isMeterExists(String meterNo) {
		return DB.getSQLValueEx(null, "SELECT COUNT(1) FROM TBL_SELFPURCHASEMETERS WHERE METERNO = ?", meterNo) > 0;
	}
}
