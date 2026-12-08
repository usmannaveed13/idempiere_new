package com.lesco.process.util;

import java.util.Calendar;
import java.util.Date;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_DueDateExtention</code> (E:\cs\pbl_cls_DueDateExtention.java): the checks of a
 * Due Date Extension document. Same method names, same rules, same error codes.
 * <p>
 * Compiere quirks kept on purpose:
 * <ul>
 * <li>{@link #prt_int_approveChecks()} and {@link #bln_canApprove(int, int)} start with <code>if (a==1) return</code> in Compiere, so the
 * designation rules never run. They are kept switched off here (Compiere's ProcessInfo.getAD_Desig_ID does not exist in iDempiere and
 * is not needed).</li>
 * <li>Working days are counted from the due date (included) up to the extended date (excluded), Monday to Friday.</li>
 * </ul>
 * Dates must be day dates (time 00:00), as Compiere parsed them from "yyyy-MM-dd" text.
 */
public class DueDateExtentionChecks {

	private final Date m_dueDate;
	private final Date m_extDate;
	private int m_int_mAmunt = 0;
	private int m_int_Desig = 0;
	private double m_int_BillAmount = 0;
	private boolean m_bln_approveChecks = false;

	/** Compiere constructor used by approve (with designation and bill amount) */
	public DueDateExtentionChecks(Date p_dueDate, Date p_extDueDate, int p_int_mAmunt, int p_int_Desig, double p_int_BillAmount) {
		m_dueDate = p_dueDate;
		m_extDate = p_extDueDate;
		m_int_mAmunt = p_int_mAmunt;
		m_int_Desig = p_int_Desig;
		m_bln_approveChecks = true;
		m_int_BillAmount = p_int_BillAmount;
	}

	/** Compiere constructor used by submit */
	public DueDateExtentionChecks(Date p_dueDate, Date p_extDueDate, int p_int_mAmunt) {
		m_dueDate = p_dueDate;
		m_extDate = p_extDueDate;
		m_int_mAmunt = p_int_mAmunt;
	}

	/** Compiere: <code>int a=1; if(a==1) return 0;</code> - the designation rules below it never run */
	private int prt_int_approveChecks() {
		return 0;
	}

	/** Compiere: <code>int a=1; if(a==1) return true;</code> - always true */
	public boolean bln_canApprove(int p_int_Desig, int p_int_BillAmount) {
		return true;
	}

	/** Queue OU code by days and bill amount (Compiere: computed but not used by pbl_int_UpdateDoc_1; kept for completeness) */
	public int int_queueOUCode(int p_int_CustOUCode, int p_int_BillAmount) {
		m_int_BillAmount = p_int_BillAmount;
		long int_days = ((m_extDate.getTime() - m_dueDate.getTime()) / 86400000);
		if (int_days > 5 && int_days <= 10)
			return p_int_CustOUCode / 10000 * 10000;
		if (int_days <= 3 && p_int_BillAmount <= 10000)
			return p_int_CustOUCode / 1 * 1;
		if (int_days <= 3 && p_int_BillAmount <= 25000)
			return p_int_CustOUCode / 10 * 10;
		if (int_days <= 5 && p_int_BillAmount <= 200000)
			return p_int_CustOUCode / 100 * 100;
		if (int_days <= 5 && p_int_BillAmount <= 500000)
			return p_int_CustOUCode / 10000 * 10000;
		return 10000;
	}

	/** Extended date must be after the due date (5000) and at most 10 working days after it (5001) */
	private int prt_int_extDueDateChecks() {
		if (m_dueDate.compareTo(m_extDate) >= 0)
			return 5000;
		if (!prt_bln_perform15DayCheck())
			return 5001;
		return 0;
	}

	/** Customer service centres: extended date after the due date (5000) and at most 3 working days after it (5563) */
	private int prt_int_extDueDateChecks_1() {
		if (m_dueDate.compareTo(m_extDate) >= 0)
			return 5000;
		if (!prt_bln_performCustomerServicesDayCheck())
			return 5563;
		return 0;
	}

	private boolean prt_bln_performCustomerServicesDayCheck() {
		return workingDays() <= 3;
	}

	/** Compiere name says 15, the rule is 10 working days */
	private boolean prt_bln_perform15DayCheck() {
		return workingDays() <= 10;
	}

	/** Mon-Fri days from the due date (included) up to the extended date (excluded) */
	private int workingDays() {
		Calendar cal1 = Calendar.getInstance();
		Calendar cal2 = Calendar.getInstance();
		cal1.setTime(m_dueDate);
		cal2.setTime(m_extDate);
		int numberOfDays = 0;
		while (cal1.before(cal2)) {
			if ((Calendar.SATURDAY != cal1.get(Calendar.DAY_OF_WEEK)) && (Calendar.SUNDAY != cal1.get(Calendar.DAY_OF_WEEK)))
				numberOfDays++;
			cal1.add(Calendar.DATE, 1);
		}
		return numberOfDays;
	}

	/** Markup ticked but amount 0 (5002) */
	private int prt_int_markupAmountChecks() {
		if (m_int_mAmunt == 0)
			return 5002;
		return 0;
	}

	public int[] pbl_int_perfromChecks() {
		return pbl_int_perfromChecks(false);
	}

	/** checks for normal offices: up to 4 error codes, filled from index 0 (0 = no error) */
	public int[] pbl_int_perfromChecks(boolean chkMA) {
		int int_errorCode;
		int[] int_arr_errorCode = new int[4];
		int int_i = 0;
		if ((int_errorCode = prt_int_extDueDateChecks()) != 0)
			int_arr_errorCode[int_i++] = int_errorCode;
		if (chkMA)
			if ((int_errorCode = prt_int_markupAmountChecks()) != 0)
				int_arr_errorCode[int_i++] = int_errorCode;
		if (m_bln_approveChecks)
			if ((int_errorCode = prt_int_approveChecks()) != 0)
				int_arr_errorCode[int_i++] = int_errorCode;
		return int_arr_errorCode;
	}

	/** checks for customer service centres (OU 9001-9020) */
	public int[] pbl_int_perfromChecks_1(boolean chkMA) {
		int int_errorCode;
		int[] int_arr_errorCode = new int[4];
		int int_i = 0;
		if ((int_errorCode = prt_int_extDueDateChecks_1()) != 0)
			int_arr_errorCode[int_i++] = int_errorCode;
		if (chkMA)
			if ((int_errorCode = prt_int_markupAmountChecks()) != 0)
				int_arr_errorCode[int_i++] = int_errorCode;
		if (m_bln_approveChecks)
			if ((int_errorCode = prt_int_approveChecks()) != 0)
				int_arr_errorCode[int_i++] = int_errorCode;
		return int_arr_errorCode;
	}

	/** markup = bill amount * days * 14 / (1200 * 30) */
	public static int pbl_stc_int_CalculateMarkup(long p_lng_DueDate, long p_lng_ExtDueDate, int p_int_BillAmount) {
		long int_days = ((p_lng_ExtDueDate - p_lng_DueDate) / 86400000);
		return (int) ((p_int_BillAmount * int_days * 14) / (1200 * 30));
	}
}
