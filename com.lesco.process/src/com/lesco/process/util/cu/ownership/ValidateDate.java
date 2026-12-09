package com.lesco.process.util.cu.ownership;

import java.sql.Date;
import java.time.LocalDate;

/**
 * Port of Compiere <code>org.compiere.ca.ValidateDate.isDateLessThanSystem</code> (only in C:\Compiere2\lib\Compiere.jar, decompiled
 * to D:\lesco_fixes\compiere_decompiled\ownership\src): used by the security payment date check (error 2167) of Change of Name
 * (Ownership). Not ported: isDate1LessThanDate2 (not used by this tab).
 */
public final class ValidateDate {

	private ValidateDate() {
	}

	/**
	 * true when the date (YYYY-MM-DD) is today or earlier. Compiere compared year, month and day one after the other, which is the
	 * same as date &lt;= today. A text that is not YYYY-MM-DD throws IllegalArgumentException, as java.sql.Date.valueOf did in Compiere.
	 */
	public static boolean isDateLessThanSystem(String p_str_Date) {
		Date d = Date.valueOf(p_str_Date);
		return !d.toLocalDate().isAfter(LocalDate.now());
	}
}
