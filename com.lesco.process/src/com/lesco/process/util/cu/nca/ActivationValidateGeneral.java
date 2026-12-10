package com.lesco.process.util.cu.nca;

import java.sql.ResultSet;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.util.cu.pbl_cls_ConnectionActivationDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.misc.cls_GovtDepartment;
import com.lesco.process.util.cu.misc.cls_SeasonalCode;
import com.lesco.process.util.cu.misc.cls_StandardClassification;
import com.lesco.process.util.cu.misc.cls_TariffAndLoad;
import com.lesco.process.util.cu.misc.pbl_cls_SecurityAmount;
import com.lesco.process.util.cu.nca.ActivationValidateHelpers.*;

/**
 * Part of the port of Compiere <code>CUStateManager.pbl_bln_ValidateActivation</code> (New Connection Activation, Submit 1000074),
 * decompiled lines 1606-2221 of the deployed Compiere.jar class (2026-09-11; E:\lesco source is older, see {@link ActivationSubmit}).
 * <p>
 * Tab "New Connection Activation" (newactivation): connection date 2-year limit, application no / date, cell numbers, connection type,
 * reference no (batch / OU / master data / form data), tariff and load, WAPDA employee, bank guarantee / security required, connection
 * / security / capital cost dates, electricity duty + govt department, standard classification, rural/urban, seasonal code, income tax
 * and the tax codes.
 * <p>
 * Same checks, order, SQL text and error codes as Compiere. The top-level locals of the Compiere method that later parts read are
 * fields here (the method is split over the ActivationValidate* classes, one class per part of the window, each extending the
 * previous one). Unused-looking assignments, empty branches and catch blocks are kept as in Compiere.
 */
@SuppressWarnings({ "unused", "deprecation", "removal" })
public abstract class ActivationValidateGeneral extends ActivationValidateBase {

	protected String str_AppNo;
	protected String str_AppDate;
	protected String str_NewRefNo;
	protected String str_ConnectionType;
	protected String str_Trf;
	protected String str_Load;
	protected String str_ConnDate;
	protected String str_GDC;
	protected String str_IsAMR;
	protected String str_SCC;
	protected String str_RU;
	protected String str_EDC;
	protected String str_SeasonalCode;
	protected String str_ITCode;
	protected String str_ERP_TRACKING_NO;
	protected String str_GST_CODE;
	protected String str_ETAX_CODE;
	protected String str_FTAX_CODE;
	protected String str_STAX_CODE;
	protected String str_ITS_CODE;
	protected String str_RETAILERSALESTAX;
	protected String str_ADDITIONALSALESTAX;
	protected String str_ADVANCEINCOMETAX;
	protected String str_cableOperator;
	protected String str_Name;
	protected String str_RelType;
	protected String str_RelName;
	protected String str_Address;
	protected String str_City;
	protected String str_Area;
	protected String str_Block;
	protected String str_NIC;
	protected String str_STRNO;
	protected String str_ETAXEXEMPT;
	protected String str_Cell;
	protected String str_Cell1;
	protected String str_Cell2;
	protected String str_Cell3;
	protected String str_Cell4;
	protected String str_IsOC;
	protected String str_TotalOC;
	protected String str_IsCapCost;
	protected String str_CC_Total;
	protected String str_CC_DP_Date;
	protected String str_CC_Bank;
	protected String str_CC_Inst;
	protected String str_IsSecurity;
	protected String str_Sec_Total;
	protected String str_Sec_DP;
	protected String str_Sec_DP_Date;
	protected String str_Sec_Bank;
	protected String str_Sec_Inst;
	protected String str_Sec_AmountInst;
	protected String str_IsBankGuarantee;
	protected String str_BG_Bank;
	protected String str_BG_Amount;
	protected String str_BG_StartDate;
	protected String str_BG_ExpiryDate;
	protected String str_CResult;
	protected String str_NoOfMeters;
	protected String str_ISNETMETERING;
	protected Date AppDate;
	protected String str_connDate_qry;
	protected String last2yearMonth;
	protected SimpleDateFormat dateFormat;
	protected Date approval_date;
	protected Date conn_Date;
	protected char char_AppNo_Letter;
	protected int int_AppNo_Result;
	protected int int_CType;
	protected int int_BID;
	protected int int_OUID;
	protected int int_CNo;
	protected cls_ReferenceNo_Parser obj_parser_new;
	protected int int_new_result;
	protected int int_TrfID;
	protected int int_TrfCode;
	protected int int_NoOfTimeSlices;
	protected int int_IsSeasonalTariff;
	protected int int_TaxExemptionType;
	protected double dbl_Load;
	protected int int_TariffID;
	protected Date SecDate;
	protected Date CC_Date;
	protected cls_ConnectionDate obj_ConDate;
	protected int int_EDCode;
	protected int int_GDC;
	protected int int_SCC;
	protected int int_RUCode;
	protected int int_SeasonCode;
	protected int int_ITCode;
	protected int int_GST_CODE;
	protected int int_ETAX_CODE;
	protected int int_FTAX_CODE;
	protected int int_STAX_CODE;
	protected int int_ITS_CODE;

	/** Compiere pbl_bln_ValidateActivation, decompiled lines 1606-2221 */
	protected void pvt_vid_ValidateGeneral(pbl_cls_ConnectionActivationDocument p_obj_UserData, int int_ParentLink_ID) throws Exception {
		str_AppNo = p_obj_UserData.pbl_str_getData("newactivation", "APPLICATIONNO");
		str_AppDate = p_obj_UserData.pbl_str_getData("newactivation", "APPLICATIONDATE");
		str_NewRefNo = p_obj_UserData.pbl_str_getData("newactivation", "REFERENCENO");
		str_ConnectionType = p_obj_UserData.pbl_str_getData("newactivation", "CONNECTIONTYPE");
		str_Trf = p_obj_UserData.pbl_str_getData("newactivation", "TARIFF");
		str_Load = p_obj_UserData.pbl_str_getData("newactivation", "LOAD");
		str_ConnDate = p_obj_UserData.pbl_str_getData("newactivation", "DATEOFCONNECTION");
		str_GDC = p_obj_UserData.pbl_str_getData("newactivation", "GOVTDEPARTMENTCODE");
		str_IsAMR = p_obj_UserData.pbl_str_getData("newactivation", "ISAMR");
		str_SCC = p_obj_UserData.pbl_str_getData("newactivation", "STANDARDCLASSIFICATIONCODE");
		str_RU = p_obj_UserData.pbl_str_getData("newactivation", "RURALURBAN");
		str_EDC = p_obj_UserData.pbl_str_getData("newactivation", "ELECTRICITYDUTY");
		str_SeasonalCode = p_obj_UserData.pbl_str_getData("newactivation", "SEASONALCODE");
		str_ITCode = p_obj_UserData.pbl_str_getData("newactivation", "INCOMETAXCODE");
		str_ERP_TRACKING_NO = p_obj_UserData.pbl_str_getData("newactivation", "ERP_TRACKING_NO");
		str_GST_CODE = p_obj_UserData.pbl_str_getData("newactivation", "GST_CODE");
		str_ETAX_CODE = p_obj_UserData.pbl_str_getData("newactivation", "ETAX_CODE");
		str_FTAX_CODE = p_obj_UserData.pbl_str_getData("newactivation", "FTAX_CODE");
		str_STAX_CODE = p_obj_UserData.pbl_str_getData("newactivation", "STAX_CODE");
		str_ITS_CODE = p_obj_UserData.pbl_str_getData("newactivation", "ITS_CODE");
		str_RETAILERSALESTAX = p_obj_UserData.pbl_str_getData("newactivation", "RETAILERSALESTAX");
		str_ADDITIONALSALESTAX = p_obj_UserData.pbl_str_getData("newactivation", "ADDITIONALSALESTAX");
		str_ADVANCEINCOMETAX = p_obj_UserData.pbl_str_getData("newactivation", "ADVANCEINCOMETAX");
		str_cableOperator = p_obj_UserData.pbl_str_getData("newactivation", "CABLEOPERATOR");
		str_Name = p_obj_UserData.pbl_str_getData("act_connectioninfo", "NAME");
		str_RelType = p_obj_UserData.pbl_str_getData("act_connectioninfo", "RELATIONTYPE");
		str_RelName = p_obj_UserData.pbl_str_getData("act_connectioninfo", "RELATIONNAME");
		str_Address = p_obj_UserData.pbl_str_getData("act_connectioninfo", "ADDRESSLINE1");
		str_City = p_obj_UserData.pbl_str_getData("act_connectioninfo", "CITY");
		str_Area = p_obj_UserData.pbl_str_getData("act_connectioninfo", "AREA");
		str_Block = p_obj_UserData.pbl_str_getData("act_connectioninfo", "BLOCK");
		str_NIC = p_obj_UserData.pbl_str_getData("act_connectioninfo", "NIC");
		str_STRNO = p_obj_UserData.pbl_str_getData("act_connectioninfo", "STRNO");
		str_ETAXEXEMPT = p_obj_UserData.pbl_str_getData("act_connectioninfo", "ISGSTEXEMPTED");
		str_Cell = p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL");
		str_Cell1 = p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL1");
		str_Cell2 = p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL2");
		str_Cell3 = p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL3");
		str_Cell4 = p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL4");
		str_IsOC = p_obj_UserData.pbl_str_getData("act_othercharges", "OTHERCHARGES");
		str_TotalOC = p_obj_UserData.pbl_str_getData("act_othercharges", "TOTALOTHERCHARGES");
		str_IsCapCost = p_obj_UserData.pbl_str_getData("act_capitalcost", "CAPITALCOSTINVOLVED");
		str_CC_Total = p_obj_UserData.pbl_str_getData("act_capitalcost", "TOTALCAPITALCOST");
		str_CC_DP_Date = p_obj_UserData.pbl_str_getData("act_capitalcost", "DOWNPAYMENTDATE");
		str_CC_Bank = p_obj_UserData.pbl_str_getData("act_capitalcost", "BANKCODE");
		str_CC_Inst = p_obj_UserData.pbl_str_getData("act_capitalcost", "INSTALLMENT");
		str_IsSecurity = p_obj_UserData.pbl_str_getData("act_capitalcost", "SECURITYINVOLVED");
		str_Sec_Total = p_obj_UserData.pbl_str_getData("act_capitalcost", "TOTALSECURITY");
		str_Sec_DP = p_obj_UserData.pbl_str_getData("act_capitalcost", "DOWNPAYMENT_S");
		str_Sec_DP_Date = p_obj_UserData.pbl_str_getData("act_capitalcost", "DOWNPAYMENTDATE_S");
		str_Sec_Bank = p_obj_UserData.pbl_str_getData("act_capitalcost", "BANKCODE_S");
		str_Sec_Inst = p_obj_UserData.pbl_str_getData("act_capitalcost", "INSTALLMENT_S");
		str_Sec_AmountInst = p_obj_UserData.pbl_str_getData("act_capitalcost", "AMOUNTPERINSTALLMENT_S");
		str_IsBankGuarantee = p_obj_UserData.pbl_str_getData("act_bankgurantee", "BG_INVOLVED");
		str_BG_Bank = p_obj_UserData.pbl_str_getData("act_bankgurantee", "BANK_NAME");
		str_BG_Amount = p_obj_UserData.pbl_str_getData("act_bankgurantee", "AMOUNT");
		str_BG_StartDate = p_obj_UserData.pbl_str_getData("act_bankgurantee", "START_DATE");
		str_BG_ExpiryDate = p_obj_UserData.pbl_str_getData("act_bankgurantee", "EXPIRY_DATE");
		str_CResult = p_obj_UserData.pbl_str_getData("act_bankgurantee", "CResult");
		str_NoOfMeters = p_obj_UserData.pbl_str_getData("act_noofmeters", "NOOFMETERS");
		str_ISNETMETERING = "N";
		str_ISNETMETERING = p_obj_UserData.pbl_str_getData("act_noofmeters", "ISNETMETERING");

		try {
			if (str_ISNETMETERING == null) {
				str_ISNETMETERING = "N";
			}
		} catch (NullPointerException e) {
			str_ISNETMETERING = "N";
		}

		if (str_Sec_DP_Date == null || str_Sec_DP_Date.equals((Object)null)) {
			str_Sec_DP_Date = "";
		}

		if (str_BG_StartDate == null || str_BG_StartDate.equals((Object)null)) {
			str_BG_StartDate = "";
		}

		AppDate = null;
		str_connDate_qry = " select to_char(billcyc_month , 'yyyy-MM-dd') from tbl_md_billingcycles   where billcyc_id  = (select billcyc_id from tbl_md_billingcycles where BILLCYC_ISCURRENT = 1) - 24";
		p_obj_UserData.prt_vid_setQuery(str_connDate_qry);
		last2yearMonth = p_obj_UserData.pbl_bln_executeQuery(1);
		dateFormat = new SimpleDateFormat("yyyy-MM-dd");
		approval_date = dateFormat.parse(last2yearMonth);
		conn_Date = dateFormat.parse(str_ConnDate);
		if (conn_Date.compareTo(approval_date) < 0) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2337);
			al_ErrorList.add(2337);
		}

		char_AppNo_Letter = ' ';
		int_AppNo_Result = (new cls_ApplicationNumber(str_AppNo)).pbl_int_PerformCheck();
		if (int_AppNo_Result != 0) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_AppNo_Result);
			al_ErrorList.add(int_AppNo_Result);
		} else {
			char_AppNo_Letter = str_AppNo.charAt(0);
		}

		if (str_Cell4 != null && (str_Cell3 == null || str_Cell2 == null || str_Cell1 == null || str_Cell == null)) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2237);
			al_ErrorList.add(2237);
		}

		if (str_Cell3 != null && (str_Cell2 == null || str_Cell1 == null || str_Cell == null)) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2237);
			al_ErrorList.add(2237);
		}

		if (str_Cell2 != null && (str_Cell1 == null || str_Cell == null)) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2237);
			al_ErrorList.add(2237);
		}

		if (str_Cell1 != null && str_Cell == null) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2237);
			al_ErrorList.add(2237);
		}

		if (str_Cell != null && str_Cell.length() != 12) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2238);
			al_ErrorList.add(2238);
		}

		if (str_Cell1 != null && str_Cell1.length() != 12) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2238);
			al_ErrorList.add(2238);
		}

		if (str_Cell2 != null && str_Cell2.length() != 12) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2238);
			al_ErrorList.add(2238);
		}

		if (str_Cell3 != null && str_Cell3.length() != 12) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2238);
			al_ErrorList.add(2238);
		}

		if (str_Cell4 != null && str_Cell4.length() != 12) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2238);
			al_ErrorList.add(2238);
		}

		if (str_AppDate != null && !str_AppDate.trim().equals("")) {
			SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
			AppDate = format.parse(str_AppDate, new ParsePosition(0));
			int int_AppDate_Result = (new cls_ApplicationDate(new java.sql.Date(AppDate.getTime()))).pbl_int_PerformCheck();
			if (int_AppDate_Result != 0) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_AppDate_Result);
				al_ErrorList.add(int_AppDate_Result);
			}
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2006);
			al_ErrorList.add(2006);
		}

		int_CType = 0;
		if (str_ConnectionType != null && !str_ConnectionType.trim().equals("")) {
			int_CType = Integer.parseInt(str_ConnectionType);
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2067);
			al_ErrorList.add(2067);
		}

		int_BID = -1;
		int_OUID = -1;
		int_CNo = -1;
		obj_parser_new = new cls_ReferenceNo_Parser(str_NewRefNo);
		int_new_result = obj_parser_new.pbl_int_ParseIDs(2);
		if (1 == int_new_result) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2084);
			al_ErrorList.add(2084);
		} else if (2 != int_new_result && 3 != int_new_result) {
			if (4 != int_new_result && 5 != int_new_result) {
				if (6 == int_new_result) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2154);
					al_ErrorList.add(2154);
				} else if (7 == int_new_result) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2038);
					al_ErrorList.add(2038);
				} else if (8 == int_new_result) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2038);
					al_ErrorList.add(2038);
				} else {
					int_BID = obj_parser_new.m_int_BID;
					int_OUID = obj_parser_new.m_int_OUID;
					int_CNo = obj_parser_new.m_int_ConsumerNo;
					String int_CNoStr = String.valueOf(int_CNo);
					if (int_CNoStr.startsWith("888") && int_CNoStr.length() == 7) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2252);
						al_ErrorList.add(2252);
					}

					if (-1 == int_BID) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2027);
						al_ErrorList.add(2027);
					}

					if (-1 == int_OUID) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2029);
						al_ErrorList.add(2029);
					}

					if (int_BID == 26 || int_BID == 36) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2579);
						al_ErrorList.add(2579);
					}

					if (-1 != int_BID && -1 != int_OUID) {
						cls_ReferenceNumber obj_Refno = new cls_ReferenceNumber(int_BID, int_OUID, int_CNo);
						cls_BatchNumber obj_BNo = new cls_BatchNumber(int_BID);
						int int_BatchResult = obj_BNo.pbl_int_CheckBatchExistence();
						if (int_BatchResult != 0) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_BatchResult);
							al_ErrorList.add(int_BatchResult);
						} else if (int_CType != 0) {
							int_BatchResult = obj_BNo.pbl_int_MatchConnectionTypeWithBatch(int_CType);
							if (int_BatchResult != 0) {
								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_BatchResult);
								al_ErrorList.add(int_BatchResult);
							}
						}

						int int_OUResult = (new cls_OperationUnit(int_OUID)).pbl_int_CheckOUExistence();
						if (int_OUResult != 0) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_OUResult);
							al_ErrorList.add(int_OUResult);
						}

						if (int_BatchResult == 0 && int_OUResult == 0) {
							int int_result = obj_Refno.pbl_int_IsReferenceNoActiveInMasterData();
							if (int_result != 0) {
								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
								al_ErrorList.add(int_result);
							} else {
								if (bln_IsEditingAllowed) {
									int_result = obj_Refno.pbl_int_IsRefNoActiveInFormData_ForEdit(int_NextDocID);
								} else {
									int_result = obj_Refno.pbl_int_IsReferenceNoActiveInFormData();
								}

								if (int_result != 0) {
									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
									al_ErrorList.add(int_result);
								} else {
								}
							}
						}
					}
				}
			} else {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2153);
				al_ErrorList.add(2153);
			}
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2152);
			al_ErrorList.add(2152);
		}

		int_TrfID = -1;
		int_TrfCode = -1;
		int_NoOfTimeSlices = -1;
		int_IsSeasonalTariff = -1;
		int_TaxExemptionType = -1;
		dbl_Load = (double)-1.0F;
		int_TariffID = -1;
		if (str_Trf != null && !str_Trf.trim().equals("")) {
			if (str_Load != null && !str_Load.trim().equals("") && !str_Load.trim().equals("0")) {
				if (Double.parseDouble(str_Load) < (double)1.0F) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2254);
					al_ErrorList.add(2254);
				}

				try {
					int_TariffID = Integer.parseInt(str_Trf);
					int_TrfID = int_TariffID;
				} catch (Exception var219) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2037);
					al_ErrorList.add(2037);
				}

				try {
					dbl_Load = Double.parseDouble(str_Load);
				} catch (Exception var218) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2036);
					al_ErrorList.add(2036);
				}

				if (-1 != int_TariffID && (double)-1.0F != dbl_Load) {
					cls_TariffAndLoad obj_TL = new cls_TariffAndLoad(int_TariffID, dbl_Load);
					int int_Tariff_Result = obj_TL.pbl_int_CheckTariffExistence();
					if (int_Tariff_Result != 0) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_Tariff_Result);
						al_ErrorList.add(int_Tariff_Result);
					} else {
						int_Tariff_Result = obj_TL.pbl_int_MatchLoadWithTariff();
						if (int_Tariff_Result != 0) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_Tariff_Result);
							al_ErrorList.add(int_Tariff_Result);
						} else {
							int_TrfCode = obj_TL.pbl_int_getTariffCode();
							int_NoOfTimeSlices = obj_TL.pbl_int_getNoOfTimeSlices();
							int_IsSeasonalTariff = obj_TL.pbl_int_getIsSeasonal();
							int_TaxExemptionType = obj_TL.pbl_int_getTaxExemptionType();
							if (char_AppNo_Letter == 'W' && (int_TrfCode != 1 && int_TrfCode != 3 || !str_ConnectionType.trim().equals("1"))) {
								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2119);
								al_ErrorList.add(2119);
							}

							int_Tariff_Result = obj_TL.pbl_int_MatchConnectionTypeWithTariff(Integer.parseInt(str_ConnectionType));
							if (int_Tariff_Result != 0) {
								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_Tariff_Result);
								al_ErrorList.add(int_Tariff_Result);
							} else {
							}
						}
					}
				}
			} else {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2021);
				al_ErrorList.add(2021);
			}
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2020);
			al_ErrorList.add(2020);
		}

		if (str_ConnectionType.equals("1") && dbl_Load > (double)40.0F) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2173);
			al_ErrorList.add(2173);
		}

		if (char_AppNo_Letter == 'G' && (int_TariffID == 13 || int_TariffID == 14 || int_TariffID == 16 || int_TariffID == 17) && (str_IsBankGuarantee == null || str_IsBankGuarantee.equalsIgnoreCase("N"))) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2302);
			al_ErrorList.add(2302);
		}

		if (char_AppNo_Letter != 'W' && char_AppNo_Letter != 'G' && (str_IsSecurity == null || str_IsSecurity.equalsIgnoreCase("N"))) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2176);
			al_ErrorList.add(2176);
		}

		SecDate = null;
		if (str_IsSecurity != null && str_IsSecurity.equalsIgnoreCase("Y")) {
			if (str_Sec_DP_Date != null && !str_Sec_DP_Date.trim().equals("")) {
				SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
				SecDate = format.parse(str_Sec_DP_Date, new ParsePosition(0));
			}
		} else if (str_IsBankGuarantee != null && str_IsBankGuarantee.equalsIgnoreCase("Y") && str_BG_StartDate != null && !str_BG_StartDate.trim().equals("")) {
			SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
			SecDate = format.parse(str_Sec_DP_Date, new ParsePosition(0));
		}

		CC_Date = null;
		if (str_IsCapCost != null && str_IsCapCost.equalsIgnoreCase("Y") && str_CC_DP_Date != null && !str_CC_DP_Date.trim().equals("")) {
			SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
			CC_Date = format.parse(str_CC_DP_Date, new ParsePosition(0));
		}

		obj_ConDate = null;
		if (str_ConnDate != null && !str_ConnDate.trim().equals("")) {
			SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
			Date ConnDate = format.parse(str_ConnDate, new ParsePosition(0));
			obj_ConDate = new cls_ConnectionDate(new java.sql.Date(ConnDate.getTime()));
			int int_ConnDate_Result = obj_ConDate.pbl_int_PerformCheck(new java.sql.Date(AppDate.getTime()));
			if (int_ConnDate_Result != 0) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_ConnDate_Result);
				al_ErrorList.add(int_ConnDate_Result);
			} else {
				if (CC_Date != null) {
					int_ConnDate_Result = obj_ConDate.pbl_int_MatchWithSecDate(new java.sql.Date(CC_Date.getTime()));
					if (int_ConnDate_Result != 0) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2139);
						al_ErrorList.add(2139);
					}
				}

				if (SecDate != null) {
					int_ConnDate_Result = obj_ConDate.pbl_int_MatchWithSecDate(new java.sql.Date(SecDate.getTime()));
					if (int_ConnDate_Result != 0) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_ConnDate_Result);
						al_ErrorList.add(int_ConnDate_Result);
					}
				}
			}
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2032);
			al_ErrorList.add(2032);
		}

		int_EDCode = -1;
		if (str_EDC != null && !str_EDC.trim().equals("")) {
			int_EDCode = Integer.parseInt(str_EDC);
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2050);
			al_ErrorList.add(2050);
		}

		int_GDC = -1;
		if (int_EDCode != 5 && int_EDCode != 6) {
			if ((int_EDCode == 0 || int_EDCode == 1) && str_GDC != null && !str_GDC.trim().equals("")) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2041);
				al_ErrorList.add(2041);
			}
		} else if (str_GDC != null && !str_GDC.trim().equals("")) {
			int_GDC = Integer.parseInt(str_GDC);
			cls_GovtDepartment obj_GD = new cls_GovtDepartment(int_GDC);
			int int_result = obj_GD.pbl_int_CheckGovtDeptExistence();
			if (int_result != 0) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
				al_ErrorList.add(int_result);
			}
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2051);
			al_ErrorList.add(2051);
		}

		int_SCC = -1;
		if (str_SCC != null && !str_SCC.trim().equals("")) {
			int_SCC = Integer.parseInt(str_SCC);
			cls_StandardClassification obj_SCC = new cls_StandardClassification(int_SCC);
			int int_result = obj_SCC.pbl_int_CheckStdClfExistence();
			if (int_result != 0) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
				al_ErrorList.add(int_result);
			} else if (-1 != int_TrfID) {
				int_result = obj_SCC.pbl_int_PerformCheck(int_TrfID);
				if (int_result != 0) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
					al_ErrorList.add(int_result);
				}
			}
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2052);
			al_ErrorList.add(2052);
		}

		if (int_TariffID == 53) {
			if ((int_SCC < 549 || int_SCC > 574) && (int_SCC < 317 || int_SCC > 343) && int_SCC != 7 && (int_SCC != 9 && int_SCC != 10 && int_GDC <= 0 || int_EDCode != 6 && int_EDCode != 5)) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2218);
				al_ErrorList.add(2218);
			} else {
			}

		}

		int_RUCode = -1;
		if (str_RU != null && !str_RU.trim().equals("")) {
			int_RUCode = Integer.parseInt(str_RU);
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2053);
			al_ErrorList.add(2053);
		}

		int_SeasonCode = -1;
		if (str_SeasonalCode != null && !str_SeasonalCode.trim().equals("")) {
			int_SeasonCode = Integer.parseInt(str_SeasonalCode);
			cls_SeasonalCode obj_SC = new cls_SeasonalCode(int_SeasonCode);
			if (int_IsSeasonalTariff != -1) {
				int int_result = obj_SC.pbl_int_PerformCheck(int_IsSeasonalTariff);
				if (int_result != 0) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
					al_ErrorList.add(int_result);
				}
			}
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2054);
			al_ErrorList.add(2054);
		}

		int_ITCode = -1;
		int_GST_CODE = -1;
		int_ETAX_CODE = -1;
		int_FTAX_CODE = -1;
		int_STAX_CODE = -1;
		int_ITS_CODE = -1;
		if (str_ITCode != null && !str_ITCode.trim().equals("")) {
			int_ITCode = Integer.parseInt(str_ITCode);
			cls_IncomeTax obj_IT = new cls_IncomeTax(int_ITCode);
			int int_result = obj_IT.pbl_int_PerformCheck(int_TaxExemptionType);
			if (int_result != 0) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
				al_ErrorList.add(int_result);
			}
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2093);
			al_ErrorList.add(2093);
		}

		if (str_GST_CODE == null || str_GST_CODE.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2212);
			al_ErrorList.add(2212);
		}

		if (str_ETAX_CODE == null || str_ETAX_CODE.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2213);
			al_ErrorList.add(2213);
		}

		if (str_FTAX_CODE == null || str_FTAX_CODE.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2214);
			al_ErrorList.add(2214);
		}

		if (str_STAX_CODE == null || str_STAX_CODE.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2215);
			al_ErrorList.add(2215);
		}

		if (str_ITS_CODE == null || str_ITS_CODE.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2217);
			al_ErrorList.add(2217);
		}

		if (str_RETAILERSALESTAX == null || str_RETAILERSALESTAX.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2215);
			al_ErrorList.add(2219);
		}

		if (str_ADDITIONALSALESTAX == null || str_ADDITIONALSALESTAX.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2215);
			al_ErrorList.add(2220);
		}

		if (str_ADVANCEINCOMETAX == null || str_ADVANCEINCOMETAX.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2215);
			al_ErrorList.add(2221);
		}
	}
}
