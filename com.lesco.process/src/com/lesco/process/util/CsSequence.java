package com.lesco.process.util;

import java.util.regex.Pattern;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.DB;

/**
 * ID source of the Compiere Customer Services helper tables.
 * <p>
 * Compiere <code>MSequence.getNextID</code> does NOT use AD_Sequence for tables whose name does not start with
 * "AD_" and is at most 26 characters: it runs <code>Select &lt;TableName&gt;_SEQ.nextval from dual</code> on the Oracle
 * sequence (and silently creates it when missing). To stay in the same number range as Compiere this class does the
 * same select, but:
 * <ul>
 * <li>never touches AD_Sequence and never calls DB.getNextID / MSequence</li>
 * <li>never creates a missing sequence - it throws a clear error instead</li>
 * <li>uses no transaction (trxName null): sequence values are not transactional</li>
 * </ul>
 */
public final class CsSequence {

	/** key of CS_CUSTOMERDETAIL / CS_METERINFO / CS_BILLINSTALMENT / CS_DDE_USER / CS_BI_BUTTON rows (Compiere: Cs_CustomerDetail) */
	public static final String SEQ_CUSTOMERDETAIL = "CS_CUSTOMERDETAIL_SEQ";
	/** DDEXT_ID of CS_BIHISTORY (Compiere: CS_BIHistory) */
	public static final String SEQ_BIHISTORY = "CS_BIHISTORY_SEQ";

	/** DOC_ID of Tbl_Doc_Index (Compiere pbl_int_getNextDocID: SELECT TBL_DOC_INDEX_DOC_ID.nextval FROM DUAL) */
	public static final String SEQ_DOC_INDEX = "TBL_DOC_INDEX_DOC_ID";

	private static final Pattern NAME = Pattern.compile("[A-Z][A-Z0-9_]*");

	private CsSequence() {
	}

	/**
	 * @param seqName Oracle sequence name, e.g. {@link #SEQ_CUSTOMERDETAIL}
	 * @return next value (always &gt; 0)
	 * @throws AdempiereException if the sequence does not exist or returns no value
	 */
	public static int nextId(String seqName) {
		if (seqName == null || !NAME.matcher(seqName).matches())
			throw new AdempiereException("Invalid sequence name: " + seqName);
		int id;
		try {
			id = DB.getSQLValueEx(null, "SELECT " + seqName + ".NEXTVAL FROM DUAL");
		} catch (Exception e) {
			throw new AdempiereException("Oracle sequence " + seqName + " is missing or not accessible: " + e.getMessage(), e);
		}
		if (id <= 0)
			throw new AdempiereException("Oracle sequence " + seqName + " returned no value");
		return id;
	}
}
