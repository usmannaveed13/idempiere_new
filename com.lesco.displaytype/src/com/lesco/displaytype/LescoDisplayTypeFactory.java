package com.lesco.displaytype;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Locale;

import org.adempiere.base.IDisplayTypeFactory;
import org.compiere.util.Env;
import org.compiere.util.Language;

/**
 * Display types for LESCO custom AD_Reference rows (ValidationType='D').
 * Answers only for the LESCO IDs below; returns false/null for every other display type.
 */
public class LescoDisplayTypeFactory implements IDisplayTypeFactory {

	/** NumString - text (NVARCHAR2) */
	public static final int NUM_STRING = 10001972;
	/** ReferenceType - text (VARCHAR2) */
	public static final int REFERENCE_TYPE = 10001664;
	/** UnsignedIntNew - whole number (NUMBER) */
	public static final int UNSIGNED_INT_NEW = 10001688;
	/** IntNew - signed whole number (NUMBER); same handling as UnsignedIntNew, negatives allowed */
	public static final int INT_NEW = 1000149;
	/**
	 * UnsignedNumNew - decimal number (NUMBER(p,2..4): load, multiplying factor, readings, rents). Handled as TEXT, the same way the
	 * window grid already read it: without an entry here iDempiere had no Java class for it (Object), so the PO loaded the
	 * column as null and every save of a changed value failed with "Could not save changes" (SaveErrorDataChanged).
	 */
	public static final int UNSIGNED_NUM_NEW = 10001689;
	/**
	 * LString - text. Intentionally OFF (-1) for now: the real AD_Reference_ID (10001663)
	 * must NOT be set until the LString casts in the LESCO code have been checked.
	 */
	public static final int LSTRING = -1;
	/**
	 * Month - a date shown as month and year, as in Compiere's DisplayType (isDate, class Timestamp, format "MMMMM-yyyy").
	 * Used by the BILL MONTH parameters of the Jasper reports (165 process parameters on LESCO). iDempiere gives it the date editor.
	 */
	public static final int MONTH = 10002035;
	private static final String MONTH_FORMAT = "MMMMM-yyyy";

	private static boolean isWholeNumber(int displayType) {
		return displayType == UNSIGNED_INT_NEW || displayType == INT_NEW;
	}

	@Override
	public boolean isID(int displayType) {
		return false;
	}

	@Override
	public boolean isNumeric(int displayType) {
		return isWholeNumber(displayType);
	}

	@Override
	public Integer getDefaultPrecision(int displayType) {
		return isWholeNumber(displayType) ? Integer.valueOf(0) : null;
	}

	@Override
	public boolean isText(int displayType) {
		return displayType == NUM_STRING || displayType == REFERENCE_TYPE || displayType == UNSIGNED_NUM_NEW || displayType == LSTRING;
	}

	@Override
	public boolean isDate(int displayType) {
		return displayType == MONTH;
	}

	@Override
	public boolean isLookup(int displayType) {
		return false;
	}

	@Override
	public boolean isLOB(int displayType) {
		return false;
	}

	@Override
	public DecimalFormat getNumberFormat(int displayType, Language language, String pattern) {
		if (!isWholeNumber(displayType))
			return null;
		Language lang = language != null ? language : Env.getLanguage(Env.getCtx());
		Locale locale = lang != null && lang.getLocale() != null ? lang.getLocale() : Locale.US;
		DecimalFormat format = (DecimalFormat) NumberFormat.getNumberInstance(locale);
		format.setParseIntegerOnly(true);
		format.setMaximumFractionDigits(0);
		format.setMinimumFractionDigits(0);
		format.setGroupingUsed(false);   // consumer number: no thousands separators
		return format;
	}

	@Override
	public SimpleDateFormat getDateFormat(int displayType, Language language, String pattern) {
		if (displayType != MONTH)
			return null;
		Language lang = language != null ? language : Env.getLanguage(Env.getCtx());
		Locale locale = lang != null && lang.getLocale() != null ? lang.getLocale() : Locale.US;
		SimpleDateFormat format = new SimpleDateFormat(MONTH_FORMAT, locale);
		format.setLenient(false);
		return format;
	}

	@Override
	public Class<?> getClass(int displayType, boolean yesNoAsBoolean) {
		switch (displayType) {
		case NUM_STRING:
		case REFERENCE_TYPE:
		case UNSIGNED_NUM_NEW:
		case LSTRING:
			return String.class;
		case UNSIGNED_INT_NEW:
		case INT_NEW:
			return BigDecimal.class;
		case MONTH:
			return java.sql.Timestamp.class;
		default:
			return null;
		}
	}

	@Override
	public String getSQLDataType(int displayType, String columnName, int fieldLength) {
		return null;   // never drive DDL from these custom types
	}

	@Override
	public String getDescription(int displayType) {
		switch (displayType) {
		case NUM_STRING:
			return "NumString";
		case REFERENCE_TYPE:
			return "ReferenceType";
		case UNSIGNED_NUM_NEW:
			return "UnsignedNumNew";
		case UNSIGNED_INT_NEW:
			return "UnsignedIntNew";
		case INT_NEW:
			return "IntNew";
		case LSTRING:
			return "LString";
		case MONTH:
			return "Month";
		default:
			return null;
		}
	}
}
