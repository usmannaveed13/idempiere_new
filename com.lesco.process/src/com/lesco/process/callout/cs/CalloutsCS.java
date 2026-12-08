package com.lesco.process.callout.cs;

import java.math.BigDecimal;
import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.CLogger;
import org.compiere.util.DisplayType;

import com.lesco.process.util.CsQueueButtons;

/**
 * Customer Services callouts, ported from Compiere org.compiere.cs.pbl_cls_CalloutsCS.
 * <p>
 * Only the callouts used by window 1000409 "Bill Installment" (tab CS_BillInstalment) are ported:
 * <ul>
 * <li>pbl_str_bIMarkupSet (column APPLY_MARKUP)</li>
 * <li>pbl_str_CSBI (columns DOWN_PAYMENT, MARKUP_AMOUNT, NO_OF_INSTALMENT)</li>
 * </ul>
 * Customer Services Queue: pbl_str_QueueCheckBox, pbl_str_CSQueueButtonStatus. Finalized Customer Service Transactions (1000420):
 * pbl_str_QueueCheckBox (CS_FQUEUE.SELECTED), pbl_str_CSFQueueButtonStatus. Window 1000127 "Due Date Extension": DueDate2
 * (column CS_DDE_DD), pbl_str_dDEMarkupSet (column ISMARKUP). Window 1000385 "PTV Fee Adjustment": pbl_str_PTVFeeTotal, pbl_str_PTVFeeType.
 * Window 1000422 "WE Free Supply": pbl_str_WEFSFreeUnits (GRADE, EMPCODE), pbl_str_WEFSType (UPDATETYPE), pbl_str_SelectCustIDFromRefNo (EREF_NO).
 * The code is deliberately a line-by-line port: the values are read with GridTab.getValue and parsed with
 * Integer.parseInt(value.toString()) exactly as Compiere does, so the effective results (including the NumberFormatException
 * that is swallowed when a value has decimals, e.g. "150.0") are identical. Do NOT "improve" the arithmetic.
 */
public class CalloutsCS extends CalloutEngine {

	private static final CLogger LOG = CLogger.getCLogger(CalloutsCS.class);

	/**
	 * Compiere pbl_cls_CalloutsCS.pbl_str_bIMarkupSet (E:\cs\pbl_cls_CalloutsCS.java line 237).
	 * Column APPLY_MARKUP: MARKUP_AMOUNT = (ACTUAL_AMOUNT - DOWN_PAYMENT) * 12 / 100 (Double arithmetic), 0 when not checked.
	 */
	public String pbl_str_bIMarkupSet(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null) {
			return "";
		}
		Object aAmount = p_grdTab_mTab.getValue("ACTUAL_AMOUNT");
		Object Downpayment = p_grdTab_mTab.getValue("DOWN_PAYMENT");
		if (p_obj_value.toString().equals("false") || aAmount == null)
			p_grdTab_mTab.setValue("MARKUP_AMOUNT", 0);
		else
			p_grdTab_mTab.setValue("MARKUP_AMOUNT", (Double.parseDouble(aAmount.toString())
					- Double.parseDouble(Downpayment == null ? "0" : Downpayment.toString())) * 12 / 100);
		return "";
	}

	/**
	 * Compiere pbl_cls_CalloutsCS.pbl_str_CSBI (E:\cs\pbl_cls_CalloutsCS.java line 490).
	 * Columns DOWN_PAYMENT, MARKUP_AMOUNT, NO_OF_INSTALMENT:
	 * AMOUNT_PER_INSTALMENT = ((ACTUAL_AMOUNT - DOWN_PAYMENT) + MARKUP_AMOUNT) / (NO_OF_INSTALMENT - 1) with int arithmetic,
	 * 0 when NO_OF_INSTALMENT is null or <= 1.
	 * dP, mA, aA are parsed one after the other in ONE try block: the first value that fails to parse (decimals,
	 * null) leaves itself and every value after it at 0 (same as Compiere).
	 */
	public String pbl_str_CSBI(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null) {
			return "";
		}
		Object aAmount = p_grdTab_mTab.getValue("ACTUAL_AMOUNT");
		Object nInstalment = p_grdTab_mTab.getValue("NO_OF_INSTALMENT");
		Object mAmount = p_grdTab_mTab.getValue("MARKUP_AMOUNT");
		Object dPayment = p_grdTab_mTab.getValue("DOWN_PAYMENT");
		int nI = 0, aA = 0, mA = 0, dP = 0;
		if (aAmount != null && nInstalment != null && (nI = Integer.parseInt(nInstalment.toString())) > 1) {
			try {
				dP = Integer.parseInt(dPayment.toString());
				mA = Integer.parseInt(mAmount.toString());
				aA = Integer.parseInt(aAmount.toString());
			} catch (Exception e) {
			}
			p_grdTab_mTab.setValue("AMOUNT_PER_INSTALMENT", java.math.BigDecimal.valueOf(((aA - dP) + mA) / (nI - 1)));
		} else
			p_grdTab_mTab.setValue("AMOUNT_PER_INSTALMENT", java.math.BigDecimal.ZERO);
		return "";
	}

	/**
	 * Compiere pbl_str_QueueCheckBox (E:\cs\pbl_cls_CalloutsCS.java line 761), column CS_QUEUE.SELECTED.
	 * Compiere only called GridField.refreshWindow(tab, 2) = dataRefreshAll of the buttons tab; the button row was then rewritten by
	 * pbl_str_CSQueueButtonStatus. In iDempiere the new SELECTED value is first saved (the counts are read from the DB), then NO_OF_REC /
	 * BSTATUS of CS_QUEUEBUTTONS are written (same rule as pbl_str_CSQueueButtonStatus) and the buttons tab is reloaded so its
	 * read-only logic is evaluated again (Tab View and Consolidated View).
	 */
	public String pbl_str_QueueCheckBox(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		try {
			Object filter = p_grdTab_mTab.getValue("CS_QUEUEFILTER_ID");
			if (filter == null)
				return "";
			int filterId = Integer.parseInt(filter.toString());
			if (!p_grdTab_mTab.dataSave(false)) {
				LOG.warning(p_grdTab_mTab.getTableName() + " row not saved, button state not updated");
				return "";
			}
			// same callout on CS_FQUEUE.SELECTED (window 1000420 "Finalized Customer Service Transactions"): buttons row CS_FQUEUEBUTTONS
			if (CsQueueButtons.TABLE_FQUEUE.equalsIgnoreCase(p_grdTab_mTab.getTableName())) {
				CsQueueButtons.updateFinalized(filterId);
				CsQueueButtons.refreshTabs(p_int_WindowNo, CsQueueButtons.TABLE_FBUTTONS);
				return "";
			}
			CsQueueButtons.update(filterId);
			CsQueueButtons.refreshTabs(p_int_WindowNo, CsQueueButtons.TABLE_BUTTONS);
		} catch (Exception e) {
			LOG.log(Level.SEVERE, "pbl_str_QueueCheckBox", e);
		}
		return "";
	}

	/**
	 * Compiere pbl_str_CSQueueButtonStatus (E:\cs\pbl_cls_CalloutsCS.java line 374), column CS_QUEUEBUTTONS.VIEWDETAILS.
	 * NO_OF_REC = selected rows of the filter, BSTATUS = 0 / 1 (all selected are 'Submitted') / 3 (mixed). Written through the tab like Compiere.
	 */
	public String pbl_str_CSQueueButtonStatus(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		try {
			Object recID = p_grdTab_mTab.getValue("CS_QUEUEFILTER_ID");
			if (recID == null)
				return "";
			int[] st = CsQueueButtons.state(Integer.parseInt(recID.toString()));
			Object noRec = p_grdTab_mTab.getValue("NO_OF_REC");
			if (!(noRec != null && noRec.toString().equals("" + st[0])))
				p_grdTab_mTab.setValue("NO_OF_REC", asFieldType(p_grdTab_mTab, "NO_OF_REC", st[0]));
			// Compiere compares BSTATUS with the selected COUNT (a slip); the effect is the same, the value is always (re)written
			Object sts = p_grdTab_mTab.getValue("BSTATUS");
			if (!(sts != null && sts.toString().equals("" + st[0])))
				p_grdTab_mTab.setValue("BSTATUS", asFieldType(p_grdTab_mTab, "BSTATUS", st[1]));
		} catch (Exception e) {
			// Compiere swallowed every exception here
			LOG.log(Level.WARNING, "pbl_str_CSQueueButtonStatus", e);
		}
		return "";
	}

	/**
	 * Compiere pbl_str_CSFQueueButtonStatus (E:\cs\pbl_cls_CalloutsCS.java line 461), column CS_FQUEUEBUTTONS.VIEWDETAILS (window 1000420):
	 * NO_OF_REC = selected CS_FQUEUE rows of the filter (View Details / Print Transaction need exactly 1: @NO_OF_REC@!1). Errors swallowed.
	 */
	public String pbl_str_CSFQueueButtonStatus(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		try {
			Object recID = p_grdTab_mTab.getValue("CS_QUEUEFILTER_ID");
			if (recID == null)
				return "";
			int n = CsQueueButtons.stateFinalized(Integer.parseInt(recID.toString()));
			Object noRec = p_grdTab_mTab.getValue("NO_OF_REC");
			if (!(noRec != null && noRec.toString().equals("" + n)))
				p_grdTab_mTab.setValue("NO_OF_REC", asFieldType(p_grdTab_mTab, "NO_OF_REC", n));
		} catch (Exception e) {
			LOG.log(Level.WARNING, "pbl_str_CSFQueueButtonStatus", e);
		}
		return "";
	}

	/**
	 * Compiere pbl_cls_CalloutsCS.DueDate2 (E:\cs\pbl_cls_CalloutsCS.java line 103), column CS_DUEDATEEXT.CS_DDE_DD (window 1000127).
	 * Sets CS_DDE_DD2 (text DD/MM/YYYY) = 2nd due date of the extended date (DB function FNC_GET_2ND_DUEDATE) when the billing month is
	 * Oct-2024 or later and the extended date is not before the bill due date; otherwise the extended date itself.
	 * <p>
	 * Differences from the Compiere text, same result: (1) the NEW extended date is passed as a bind value instead of being read back from
	 * CS_DUEDATEEXT (the row is not saved yet when the callout runs; the real data shows the 2nd due date of the new date was stored);
	 * (2) the text columns BILLING_MONTH ("Apr -2026") and DUE_DATE ("28-Apr-2026") and the date literal are converted with explicit
	 * formats instead of the session NLS format. Errors are swallowed as in Compiere.
	 */
	public String DueDate2(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object obj_ParentID = p_grdTab_mTab.getValue("CS_PANELFILTER_ID");
		if (obj_ParentID == null)
			return "";
		try {
			int int_recID = obj_ParentID instanceof Number ? ((Number) obj_ParentID).intValue() : Integer.parseInt(obj_ParentID.toString());
			java.sql.Timestamp extDate = p_obj_value instanceof java.sql.Timestamp ? (java.sql.Timestamp) p_obj_value
					: new java.sql.Timestamp(((java.util.Date) p_obj_value).getTime());
			String s2ndDueDate = org.compiere.util.DB.getSQLValueStringEx(null, "SELECT CASE WHEN "
					+ "TO_DATE(CD.BILLING_MONTH,'MON -YYYY','NLS_DATE_LANGUAGE=ENGLISH') >= DATE '2024-10-01' "
					+ "AND TRUNC(?) >= TO_DATE(CD.DUE_DATE,'DD-Mon-YYYY','NLS_DATE_LANGUAGE=ENGLISH') "
					+ "THEN TO_CHAR(FNC_GET_2ND_DUEDATE(TRUNC(?)),'DD/MM/YYYY') ELSE TO_CHAR(TRUNC(?),'DD/MM/YYYY') END "
					+ "FROM CS_DueDateExt DDE INNER JOIN CS_CUSTOMERDETAIL CD ON CD.CS_PANELFILTER_ID = DDE.CS_PANELFILTER_ID "
					+ "WHERE DDE.cs_panelfilter_id = ?", extDate, extDate, extDate, int_recID);
			p_grdTab_mTab.setValue("CS_DDE_DD2", s2ndDueDate == null ? "" : s2ndDueDate);
		} catch (Exception e) {
			LOG.log(Level.WARNING, "DueDate2", e); // Compiere: catch(Exception e){}
		}
		return "";
	}

	/**
	 * Compiere pbl_cls_CalloutsCS.pbl_str_dDEMarkupSet (E:\cs\pbl_cls_CalloutsCS.java line 207), column CS_DUEDATEEXT.ISMARKUP.
	 * Not ticked (or no ACTUAL_AMOUNT): MARKUPAMOUNT = 0. Ticked: pbl_stc_int_CalculateMarkup with CS_DDE_DD as BOTH dates (Compiere quirk,
	 * kept) = 0 days = 0. In the AD the field ISMARKUP is read-only, so this only runs when that changes.
	 */
	public String pbl_str_dDEMarkupSet(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object aAmount = p_grdTab_mTab.getValue("ACTUAL_AMOUNT");
		if (p_obj_value.toString().equals("false") || p_obj_value.toString().equals("N") || aAmount == null)
			p_grdTab_mTab.setValue("MARKUPAMOUNT", asFieldType(p_grdTab_mTab, "MARKUPAMOUNT", 0));
		else {
			try {
				java.sql.Timestamp obj_DueDate = (java.sql.Timestamp) p_grdTab_mTab.getValue("CS_DDE_DD");
				java.sql.Timestamp obj_ExtDate = (java.sql.Timestamp) p_grdTab_mTab.getValue("CS_DDE_DD");
				int markup = com.lesco.process.util.DueDateExtentionChecks.pbl_stc_int_CalculateMarkup(obj_DueDate.getTime(),
						obj_ExtDate.getTime(), Integer.parseInt(aAmount.toString()));
				p_grdTab_mTab.setValue("MARKUPAMOUNT", asFieldType(p_grdTab_mTab, "MARKUPAMOUNT", markup));
			} catch (Exception exp) {
				// Compiere: catch(Exception exp){}
			}
		}
		return "";
	}

	/**
	 * Compiere pbl_cls_CalloutsCS.pbl_str_PTVFeeTotal (E:\cs\pbl_cls_CalloutsCS.java line 251), window 1000385 Adjust PTV Fee.
	 * ADJTYPE "0" (Credit): Amount = months x sets x MULTIPLAYVALUE x (-1); otherwise sets &gt; 0: months x sets x MULTIPLAYVALUE, else 0.
	 * No ADJTYPE: nothing is set. Compiere threw a NullPointerException with no MULTIPLAYVALUE; here it counts as 0.
	 */
	public String pbl_str_PTVFeeTotal(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object dbCrd = p_grdTab_mTab.getValue("ADJTYPE");
		if (dbCrd == null)
			return "";
		int months = toInt(p_grdTab_mTab.getValue("NO_OF_MONTHS"));
		int sets = toInt(p_grdTab_mTab.getValue("NO_OF_SETS"));
		int mv = toInt(p_grdTab_mTab.getValue("MULTIPLAYVALUE"));
		int total;
		if (dbCrd.toString().equals("0"))
			total = months * sets * mv * (-1);
		else
			total = sets > 0 ? months * sets * mv : 0;
		p_grdTab_mTab.setValue("Amount", asFieldType(p_grdTab_mTab, "Amount", total));
		return "";
	}

	/**
	 * Compiere pbl_cls_CalloutsCS.pbl_str_PTVFeeType (E:\cs\pbl_cls_CalloutsCS.java line 286), column ADJTYPE of CS_PTVFEEADJ.
	 * "2" (blank / exempt): months and sets to 0, EXEMPT_FEE ticked when NO_OF_SETS had a value (Compiere quirk: it compared the
	 * number with "true", so any value ticks it), no total. "1" (Debit): EXEMPT_FEE unticked. Then (not for "2") pbl_str_PTVFeeTotal.
	 */
	public String pbl_str_PTVFeeType(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		String type = p_obj_value.toString();
		if (type.equals("2")) {
			Object noOFMonths = p_grdTab_mTab.getValue("NO_OF_MONTHS");
			Object noOfSets = p_grdTab_mTab.getValue("NO_OF_SETS");
			if (noOFMonths != null && !(isZero(noOFMonths) || noOFMonths.toString().equals("")))
				p_grdTab_mTab.setValue("NO_OF_MONTHS", asFieldType(p_grdTab_mTab, "NO_OF_MONTHS", 0));
			if (noOfSets != null && !(isZero(noOfSets) || noOfSets.toString().equals("")))
				p_grdTab_mTab.setValue("NO_OF_SETS", asFieldType(p_grdTab_mTab, "NO_OF_SETS", 0));
			if (noOfSets != null && !(noOfSets.toString().equals("true")))
				p_grdTab_mTab.setValue("EXEMPT_FEE", Boolean.TRUE);
			return "";
		} else if (type.equals("1")) {
			Object exempt_fee = p_grdTab_mTab.getValue("EXEMPT_FEE");
			if (exempt_fee != null && !(exempt_fee.toString().equals("false") || exempt_fee.toString().equals("N")))
				p_grdTab_mTab.setValue("EXEMPT_FEE", Boolean.FALSE);
		}
		pbl_str_PTVFeeTotal(p_ctx, p_int_WindowNo, p_grdTab_mTab, p_grdFld_mField, p_obj_value);
		return "";
	}

	/**
	 * Compiere pbl_cls_CalloutsCS.pbl_str_WEFSFreeUnits (E:\cs\pbl_cls_CalloutsCS.java line 627), columns GRADE and EMPCODE of
	 * CS_WapdaEmpFreeSupply (window 1000422 WE Free Supply). Employee code 10 counts as 0; codes 5-9 tick ISRETIRED, others untick it;
	 * MONTHLYFREEUNITS = free units of grade / code (WEFREEUNITSTRUCTURE). Nothing happens while grade or code is empty.
	 */
	public String pbl_str_WEFSFreeUnits(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object g = p_grdTab_mTab.getValue("GRADE");
		Object ec = p_grdTab_mTab.getValue("EMPCODE");
		Object iR = p_grdTab_mTab.getValue("ISRETIRED");
		if (g == null || ec == null)
			return "";
		int grade, empcode;
		try {
			grade = Integer.parseInt(g.toString().trim());
			empcode = Integer.parseInt(ec.toString().trim());
		} catch (NumberFormatException e) {
			return ""; // Compiere: the exception ended the callout
		}
		if (empcode == 10)
			empcode = 0;
		if (empcode > 4 && empcode <= 9) {
			if (iR != null && !(iR.toString().equals("Y") || iR.toString().equals("true")))
				setTyped(p_grdTab_mTab, "ISRETIRED", "Y");
		} else {
			if (iR != null && !(iR.toString().equals("N") || iR.toString().equals("false")))
				setTyped(p_grdTab_mTab, "ISRETIRED", "N");
		}
		setTyped(p_grdTab_mTab, "MONTHLYFREEUNITS", new com.lesco.process.util.WapdaEmpFreeSupplyChecks().pbl_int_getFreeUnits(grade, empcode));
		return "";
	}

	/**
	 * Compiere pbl_cls_CalloutsCS.pbl_str_WEFSType (E:\cs\pbl_cls_CalloutsCS.java line 657), column UPDATETYPE. Change (2) / Remove (3) with an
	 * empty name: the current WAPDA employee record of the form's customer (CUST_ID_REF) is loaded into the form.
	 */
	public String pbl_str_WEFSType(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		String type = p_obj_value.toString();
		if (!(type.equals("2") || type.equals("3")))
			return "";
		Object name = p_grdTab_mTab.getValue("NAME");
		if (!(name == null || name.toString().equals("")))
			return "";
		Object cID = p_grdTab_mTab.getValue("CUST_ID_REF");
		int custID = cID == null ? 0 : toInt(cID);
		java.sql.PreparedStatement ps = null;
		java.sql.ResultSet rs = null;
		try {
			ps = org.compiere.util.DB.prepareStatement("SELECT WE_EPFNO,WE_NAME,WE_MONTHLYFREEUNITS,WE_BALANCEUNITS,WCD_ID,"
					+ "we_dateofjoining,WE_SPECIALCODE,WE_BPSCODE,WE_Cust_Id_Ref,cust_B_ID_Ref||'-'||cust_ou_id_ref||'-'||cust_consumerNo RefNo,"
					+ "WE_NIC,WE_CONT_EXP_DATE,WE_PPONO,WE_WC_CODE_ID_REF FROM tbl_md_WapdaEmployee "
					+ "INNER JOIN tbl_md_WapdaCompanyDeptCodes ON WE_WDC_ID_REF=WCD_ID INNER JOIN tbl_md_customers ON cust_id=we_cust_id_ref "
					+ "WHERE WE_Cust_ID_Ref = ?", null);
			ps.setInt(1, custID);
			rs = ps.executeQuery();
			if (rs.next()) {
				int empcode = rs.getInt(7);
				setTyped(p_grdTab_mTab, "EPF_NO", rs.getInt(1));
				setTyped(p_grdTab_mTab, "NAME", rs.getString(2));
				setTyped(p_grdTab_mTab, "MONTHLYFREEUNITS", rs.getInt(3));
				setTyped(p_grdTab_mTab, "BALANCEUNITS", rs.getInt(4));
				setTyped(p_grdTab_mTab, "DEPTCODE", rs.getInt(5));
				setTyped(p_grdTab_mTab, "DATEOFJOINING", rs.getTimestamp(6));
				setTyped(p_grdTab_mTab, "EMPCODE", empcode);
				setTyped(p_grdTab_mTab, "GRADE", rs.getInt(8));
				setTyped(p_grdTab_mTab, "CUSTID", rs.getInt(9));
				setTyped(p_grdTab_mTab, "EREF_NO", rs.getString(10));
				setTyped(p_grdTab_mTab, "UNITSTOBEADJUSTED", 0);
				setTyped(p_grdTab_mTab, "NIC", rs.getString(11));
				setTyped(p_grdTab_mTab, "EXPIRYDATE", rs.getTimestamp(12));
				String str_ppono = rs.getString(13);
				if (empcode > 4 && empcode <= 9) {
					if (str_ppono != null && !str_ppono.equals(""))
						setTyped(p_grdTab_mTab, "PPO_NO", str_ppono);
					else
						setTyped(p_grdTab_mTab, "PPO_NO", rs.getInt(1) + "");
				}
				setTyped(p_grdTab_mTab, "COMPNY_CODE", rs.getString(14));
			}
		} catch (Exception e) {
			LOG.log(Level.WARNING, "WEFSType", e); // Compiere: printStackTrace
		} finally {
			org.compiere.util.DB.close(rs, ps);
		}
		return "";
	}

	/**
	 * Compiere pbl_cls_CalloutsCS.pbl_str_SelectCustIDFromRefNo (E:\cs\pbl_cls_CalloutsCS.java line 318), column EREF_NO:
	 * "batch-ou-consumer" ids (cls_ReferenceNo_Parser) -> CUSTID, 0 when no customer has them.
	 */
	public String pbl_str_SelectCustIDFromRefNo(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		try {
			int[] ids = com.lesco.process.process.cs.CustomerServicesFinalizeFilter.parseReferenceNo(p_obj_value.toString());
			int custId = org.compiere.util.DB.getSQLValueEx(null, "SELECT cust_id FROM tbl_md_customers WHERE cust_b_id_ref = ? "
					+ "AND cust_ou_id_ref = ? AND cust_consumerno = ?", ids[0], ids[1], ids[2]);
			setTyped(p_grdTab_mTab, "CUSTID", Math.max(custId, 0));
		} catch (Exception e) {
			LOG.log(Level.WARNING, "SelectCustIDFromRefNo", e); // Compiere: catch(Exception e){}
		}
		return "";
	}

	/** set a value converted to the class the grid holds for the column (Integer / BigDecimal / String / Boolean / Timestamp) */
	private static void setTyped(GridTab tab, String column, Object value) {
		GridField f = tab.getField(column);
		if (f == null)
			return;
		Object v = value;
		if (value != null) {
			Class<?> c = DisplayType.getClass(f.getDisplayType(), true);
			if (c == Integer.class)
				v = Integer.valueOf(toInt(value));
			else if (c == BigDecimal.class)
				v = value instanceof BigDecimal ? value : BigDecimal.valueOf(toInt(value));
			else if (c == String.class)
				v = value.toString();
			else if (c == Boolean.class)
				v = Boolean.valueOf("Y".equals(value.toString()) || "true".equals(value.toString()));
		}
		tab.setValue(f, v);
	}

	/** Integer.parseInt of the Compiere code, for the Integer / BigDecimal / String the grid holds; null or not a number = 0 */
	private static int toInt(Object o) {
		if (o == null)
			return 0;
		if (o instanceof Number)
			return ((Number) o).intValue();
		try {
			return new BigDecimal(o.toString().trim()).intValue();
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	/** "0" of the Compiere text compare, also for 0.0 / BigDecimal 0E+2 */
	private static boolean isZero(Object o) {
		if (o instanceof Number)
			return ((Number) o).doubleValue() == 0;
		return o.toString().equals("0");
	}

	/** value of the class the grid buffer holds for the column (Integer / BigDecimal / String) */
	private static Object asFieldType(GridTab tab, String column, int value) {
		GridField f = tab.getField(column);
		Class<?> c = f == null ? null : DisplayType.getClass(f.getDisplayType(), false);
		if (c == Integer.class)
			return Integer.valueOf(value);
		if (c == BigDecimal.class)
			return BigDecimal.valueOf(value);
		return String.valueOf(value);
	}
}
