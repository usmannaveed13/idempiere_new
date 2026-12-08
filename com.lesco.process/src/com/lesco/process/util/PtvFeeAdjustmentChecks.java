package com.lesco.process.util;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_PTVFeeAdjustment</code> (E:\cs\pbl_cls_PTVFeeAdjustment.java): the checks of a PTV Fee
 * Adjustment document. Same method names, rules and error codes.
 * <ul>
 * <li>5020 No. of months &gt; 24</li>
 * <li>5023 amount 0; 5021 amount not a multiple of 35 (domestic, MultiplayValue 35) or 60 (others) - Compiere's message says 25/50</li>
 * <li>5022 credit (type 0): more sets than the customer has (the debit check 5024 is commented out in Compiere)</li>
 * </ul>
 */
public class PtvFeeAdjustmentChecks {

	private final int m_int_amount;
	private final int m_int_nMonth;
	private final int m_int_tTvs;
	private final int m_int_nSets;
	private final int m_int_dbrCrdType;
	private final boolean m_bln_isDomestic;

	public PtvFeeAdjustmentChecks(int p_int_dbrCrdType, int p_int_aAmount, int p_int_nMonths, boolean p_bln_isDomestic, int p_int_tTvs,
			int p_int_nSets) {
		m_int_amount = p_int_aAmount;
		m_int_nMonth = p_int_nMonths;
		m_bln_isDomestic = p_bln_isDomestic;
		m_int_tTvs = p_int_tTvs;
		m_int_nSets = p_int_nSets;
		m_int_dbrCrdType = p_int_dbrCrdType;
	}

	/** amount must be non zero and a multiple of 35 (domestic) or 60 */
	private int prt_int_adjustedAmount() {
		int d;
		if (m_int_amount == 0)
			return 5023;
		if (m_bln_isDomestic)
			d = 35;
		else
			d = 60;
		if ((m_int_amount % d) != 0)
			return 5021;
		return 0;
	}

	/** months must be at most 24 */
	private int prt_int_MonthsChecks() {
		if (m_int_nMonth > 24)
			return 5020;
		return 0;
	}

	/** credit (type 0): not more sets than the customer has */
	private int prt_int_TVSetsChecks() {
		if (m_int_dbrCrdType == 0) {
			if (m_int_nSets > m_int_tTvs)
				return 5022;
		}
		return 0;
	}

	/** up to 5 error codes, filled from index 0 (0 = no error) */
	public int[] pbl_int_perfromChecks() {
		int[] errorCodes = new int[5];
		int errorCode;
		int i = 0;
		if ((errorCode = prt_int_MonthsChecks()) != 0)
			errorCodes[i++] = errorCode;
		if ((errorCode = prt_int_adjustedAmount()) != 0)
			errorCodes[i++] = errorCode;
		if ((errorCode = prt_int_TVSetsChecks()) != 0)
			errorCodes[i++] = errorCode;
		return errorCodes;
	}
}
