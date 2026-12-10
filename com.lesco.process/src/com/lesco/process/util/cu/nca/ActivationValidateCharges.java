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
 * decompiled lines 2222-2907 of the deployed Compiere.jar class (2026-09-11; E:\lesco source is older, see {@link ActivationSubmit}).
 * <p>
 * Cable operator (CABLE_OPERATER_HEADER / CABLE_OPERATER_DETAIL), tab "Connection Info" (act_connectioninfo: name, relation, address,
 * city, area/block, NIC), "Other Charges" (act_othercharges + othercharges), "Capital Cost and Security" (act_capitalcost) and "Bank
 * Guarantee" (act_bankgurantee): the checks and the TBL_CABLEDETAIL / TBL_CABLEINFO / tbl_otherchargesdetails / TBL_BILLINSTALLMENT /
 * tbl_BANKGURANTEE inserts.
 * <p>
 * Same checks, order, SQL text and error codes as Compiere. The top-level locals of the Compiere method that later parts read are
 * fields here (the method is split over the ActivationValidate* classes, one class per part of the window, each extending the
 * previous one). Unused-looking assignments, empty branches and catch blocks are kept as in Compiere.
 */
@SuppressWarnings({ "unused", "deprecation", "removal" })
public abstract class ActivationValidateCharges extends ActivationValidateGeneral {

	protected int int_NIC_Result;
	protected int int_TotalOC;
	protected int int_Total_OC_Calculated;
	protected int int_CC_Total;
	protected int int_CC_NoOfInstallments;
	protected int int_Sec_Total;
	protected int int_Sec_NoOfInstallments;
	protected int int_Sec_DownPayment;
	protected double dbl_Sec_AmountPerInstallment;
	protected double dbl_Sec_CalTotalSec;
	protected int BillCyc_ID;
	protected String QUERY;
	protected int int_BG_Total;

	/** Compiere pbl_bln_ValidateActivation, decompiled lines 2222-2907 */
	protected void pvt_vid_ValidateCharges(pbl_cls_ConnectionActivationDocument p_obj_UserData, int int_ParentLink_ID) throws Exception {
		if (str_cableOperator.charAt(0) != 'Y') {
			cableOperator_value = 0;
		} else {
			cableOperator_value = 1;
			String cableOperatorType = null;
			int noOfPoles = 0;
			String fixture = null;
			int quality = 0;
			query = "select * from CABLE_OPERATER_HEADER where NEWACTIVATION_ID=" + this.m_int_recID;
			p_obj_UserData.pbl_bln_addNewTable("cableoperaterheader", query);

			while(p_obj_UserData.pbl_bln_isNextRowAvailable("cableoperaterheader")) {
				if (p_obj_UserData.pbl_str_getData("cableoperaterheader", "CABLEOPERATORTYPE") != null) {
					cableOperatorType = p_obj_UserData.pbl_str_getData("cableoperaterheader", "CABLEOPERATORTYPE").toString();
				} else {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2165);
					al_ErrorList.add(2165);
				}

				if (p_obj_UserData.pbl_str_getData("cableoperaterheader", "NOOFPOLES") != null) {
					noOfPoles = Integer.parseInt(p_obj_UserData.pbl_str_getData("cableoperaterheader", "NOOFPOLES").toString());
				}
			}

			int grandTotalFixture = 0;
			query = "select * from CABLE_OPERATER_DETAIL where NEWACTIVATION_ID=" + this.m_int_recID;
			p_obj_UserData.pbl_bln_addNewTable("cableoperaterdetail", query);

			while(p_obj_UserData.pbl_bln_isNextRowAvailable("cableoperaterdetail")) {
				int totalFixtureAmount = 0;
				if (p_obj_UserData.pbl_str_getData("cableoperaterdetail", "FIXTURES") != null) {
					fixture = p_obj_UserData.pbl_str_getData("cableoperaterdetail", "FIXTURES").toString();
				}

				if (p_obj_UserData.pbl_str_getData("cableoperaterdetail", "QUALITY") != null) {
					quality = Integer.parseInt(p_obj_UserData.pbl_str_getData("cableoperaterdetail", "QUALITY").toString());
				} else {
					quality = 0;
				}

				if (fixture != null && quality == 0) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2166);
					al_ErrorList.add(2166);
				}

				int CabFixrateRate = 0;
				if (fixture != null && quality != 0) {
					query = "select CABFIXR_RATE from TBL_MD_CABLEFIXTURESRATES where CABFIXR_CABOPTYP_ID_REF='" + cableOperatorType + "' and CABFIXR_CABFIX_ID_REF='" + fixture + "'";
					p_obj_UserData.prt_vid_setQuery(query);
					if (p_obj_UserData.pbl_bln_executeQuery(1) != null) {
						CabFixrateRate = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
					}

					int result = CabFixrateRate * quality;
					totalFixtureAmount += result;
					grandTotalFixture += totalFixtureAmount;
					query = "insert into TBL_CABLEDETAIL(UCABD_DOC_ID_REF,UCABD_CUST_ID_REF,UCABD_CABFIXR_ID_REF,UCABD_FIXTUREQTY,UCABD_TOTALFIXTUREAMOUNT,UCABD_VERSION)values(" + int_NextDocID + ",0,'" + fixture + "'," + quality + "," + totalFixtureAmount + "," + int_Version + ")";
					this.m_obj_CabDetail_Queries.add(query);
				}
			}

			int perPoleRent = 0;
			query = "select CABOPTYP_PERPOLERATE from TBL_MD_CABLEOPERATORTYPE where CABOPTYP_ID=" + cableOperatorType;
			p_obj_UserData.prt_vid_setQuery(query);
			if (p_obj_UserData.pbl_bln_executeQuery(1) != null) {
				perPoleRent = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
			}

			query = "insert into tbl_cableinfo(UCABI_DOC_ID_REF,UCABI_CUST_ID_REF,UCABI_CABOPTYP_ID_REF,UCABI_NUMBEROFPOLES,UCABI_POLERENT,UCABI_GRANDTOTALFIXTURES,UCABI_VERSION)values(" + int_NextDocID + ",0,'" + cableOperatorType + "'," + noOfPoles + "," + perPoleRent + "," + grandTotalFixture + "," + int_Version + ")";
			this.m_obj_CabInfo_Queries.add(query);
		}

		if (str_Name == null || str_Name.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2019);
			al_ErrorList.add(2019);
		}

		if (str_RelType != null && !str_RelType.trim().equals("") && (str_RelName == null || str_RelName.trim().equals(""))) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2123);
			al_ErrorList.add(2123);
		}

		if (str_Address == null || str_Address.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2035);
			al_ErrorList.add(2035);
		}

		if (str_City == null || str_City.trim().equals("")) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2124);
			al_ErrorList.add(2124);
		}

		if (str_Area != null && !str_Area.trim().equals("") && (str_Block == null || str_Block.trim().equals(""))) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2131);
			al_ErrorList.add(2131);
		}

		int_NIC_Result = (new cls_NICNumber(str_NIC)).pbl_int_PerformCheck();
		if (int_NIC_Result != 0) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_NIC_Result);
			al_ErrorList.add(int_NIC_Result);
		}

		int_TotalOC = 0;
		int_Total_OC_Calculated = 0;
		if (str_IsOC != null && str_IsOC.equalsIgnoreCase("Y")) {
			if (str_TotalOC != null && !str_TotalOC.trim().equals("")) {
				try {
					int_TotalOC = Integer.parseInt(str_TotalOC);
				} catch (Exception p_obj_E) {
					p_obj_E.printStackTrace();
				}

				if (int_TotalOC <= 0) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2061);
					al_ErrorList.add(2061);
				}
			} else {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2060);
				al_ErrorList.add(2060);
			}

			String str_SelectOCQuery = "SELECT * FROM othercharges WHERE newactivation_id=" + this.m_int_recID;
			p_obj_UserData.pbl_bln_addNewTable("othercharges", str_SelectOCQuery);

			while(p_obj_UserData.pbl_bln_isNextRowAvailable("othercharges")) {
				int int_Amount = 0;

				try {
					int_Amount = Integer.parseInt(p_obj_UserData.pbl_str_getData("othercharges", "AMOUNT"));
				} catch (Exception p_obj_Exp) {
					p_obj_Exp.printStackTrace();
				}

				int_Total_OC_Calculated += int_Amount;
				if (int_Amount > 0) {
					String str_OC_Detail_Query = "insert into tbl_otherchargesdetails (UCOCD_DOC_ID_REF,UCOCD_CUST_ID_REF,UCOCD_OC_ID_REF,UCOCD_OTHERCHARGESAMOUNT,UCOCD_VERSION) values(" + int_NextDocID + "," + "0," + p_obj_UserData.pbl_str_getData("othercharges", "TITLE") + "," + p_obj_UserData.pbl_str_getData("othercharges", "AMOUNT") + "," + int_Version + ")";
					this.m_obj_OC_Queries.add(str_OC_Detail_Query);
				}
			}

			if (int_Total_OC_Calculated != int_TotalOC) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2122);
				al_ErrorList.add(2122);
			}
		}

		int_CC_Total = 0;
		int_CC_NoOfInstallments = 0;
		if (str_IsCapCost != null && str_IsCapCost.equalsIgnoreCase("Y")) {
			if (str_CC_Total != null && !str_CC_Total.trim().equals("")) {
				try {
					int_CC_Total = Integer.parseInt(str_CC_Total);
				} catch (Exception p_obj_E) {
					p_obj_E.printStackTrace();
				}

				if (int_CC_Total == 0) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2063);
					al_ErrorList.add(2063);
				}
			} else {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2062);
				al_ErrorList.add(2062);
			}

			try {
				if (str_CC_Inst != null) {
					int_CC_NoOfInstallments = Integer.parseInt(str_CC_Inst);
				}
			} catch (Exception exp) {
				exp.printStackTrace();
			}

			int Tarrif_Code = 0;
			String Query = "select TRF_CODE from tbl_md_TARIFFS where TRF_ID=" + int_TrfID;
			p_obj_UserData.prt_vid_setQuery(Query);
			if (p_obj_UserData.pbl_bln_executeQuery(1) != null) {
				Tarrif_Code = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
			}

			if (char_AppNo_Letter == 'I' && int_CC_NoOfInstallments <= 0) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2142);
				al_ErrorList.add(2142);
			} else if (char_AppNo_Letter == 'I' && int_CC_NoOfInstallments > 9 && Tarrif_Code == 1) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2157);
				al_ErrorList.add(2157);
			} else if (char_AppNo_Letter == 'I' && int_CC_NoOfInstallments > 5 && Tarrif_Code == 7) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2158);
				al_ErrorList.add(2158);
			} else if (char_AppNo_Letter == 'I' && Tarrif_Code != 1 && Tarrif_Code != 7) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2159);
				al_ErrorList.add(2159);
			}

			if (str_CC_DP_Date != null && !str_CC_DP_Date.trim().equals("")) {
				SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
				Date CCDate = format.parse(str_CC_DP_Date, new ParsePosition(0));
				cls_CapitalCostDate obj_CC_Date = new cls_CapitalCostDate(new java.sql.Date(CCDate.getTime()));
				int int_CCDate_Result = obj_CC_Date.pbl_int_PerformCheck(new java.sql.Date(AppDate.getTime()));
				if (int_CCDate_Result != 0) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_CCDate_Result);
					al_ErrorList.add(int_CCDate_Result);
				}
			} else {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2134);
				al_ErrorList.add(2134);
			}

			if (str_CC_Bank == null || str_CC_Bank.trim().equals("")) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2133);
				al_ErrorList.add(2133);
			}

			Query = "insert into TBL_BILLINSTALLMENT(UBI_DOC_ID_REF,UBI_DOWNPAYMENT,UBI_NOOFINSTALLMENT,UBI_AMOUNTPERINSTALLMENTS,UBI_PAYMENTDATE,UBI_BB_ID_REF,UBI_INSTALLMENTTYPE,UBI_VERSION) values(" + int_NextDocID + "," + p_obj_UserData.pbl_str_getData("act_capitalcost", "DOWNPAYMENT") + "," + p_obj_UserData.pbl_str_getData("act_capitalcost", "INSTALLMENT") + "," + p_obj_UserData.pbl_str_getData("act_capitalcost", "AMOUNTPERINSTALLMENT") + "," + "to_date('" + p_obj_UserData.pbl_str_getData("act_capitalcost", "DOWNPAYMENTDATE") + "','YYYY-MM-DD')," + p_obj_UserData.pbl_str_getData("act_capitalcost", "BANKCODE") + "," + "12," + int_Version + ")";
			this.m_obj_OC_Queries.add(Query);
		}

		int_Sec_Total = 0;
		int_Sec_NoOfInstallments = 0;
		int_Sec_DownPayment = 0;
		dbl_Sec_AmountPerInstallment = (double)0.0F;
		dbl_Sec_CalTotalSec = (double)0.0F;
		if (char_AppNo_Letter != 'G' || int_TariffID != 13 && int_TariffID != 14 && int_TariffID != 16 && int_TariffID != 17) {
			if (char_AppNo_Letter != 'W' && !al_ErrorList.contains(2176) && (str_Sec_DP_Date == null || str_Sec_DP_Date.trim().equals(""))) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2049);
				al_ErrorList.add(2049);
			}
		} else if (!al_ErrorList.contains(2302) && (str_BG_StartDate == null || str_BG_StartDate.trim().equals(""))) {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2305);
			al_ErrorList.add(2305);
		}

		BillCyc_ID = 0;
		QUERY = "";
		if (char_AppNo_Letter != 'W' && char_AppNo_Letter != 'G') {
			QUERY = "select BILLCYC_ID from TBL_MD_BILLINGCYCLES where BILLCYC_MONTH = trunc(to_Date('" + str_Sec_DP_Date + "','YYYY-MM-DD'),'MON')";
			BillCyc_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(QUERY);
		} else if (char_AppNo_Letter == 'G') {
			QUERY = "select BILLCYC_ID from TBL_MD_BILLINGCYCLES where BILLCYC_MONTH = trunc(to_Date('" + str_BG_StartDate + "','YYYY-MM-DD'),'MON')";
			BillCyc_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(QUERY);
		} else {
			QUERY = "SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ";
			BillCyc_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(QUERY);
		}

		if (BillCyc_ID < 32) {
			BillCyc_ID = 32;
		}

		int_BG_Total = 0;
		if (char_AppNo_Letter != 'G' || int_TariffID != 13 && int_TariffID != 14 && int_TariffID != 16 && int_TariffID != 17) {
			if (char_AppNo_Letter == 'G' && str_IsSecurity != null && str_IsSecurity.equalsIgnoreCase("Y")) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2316);
				al_ErrorList.add(2316);
			} else {
				if (str_IsSecurity != null && str_IsSecurity.equalsIgnoreCase("Y")) {
					if (str_Sec_Total != null && !str_Sec_Total.trim().equals("")) {
						try {
							int_Sec_Total = Integer.parseInt(str_Sec_Total);
						} catch (Exception p_obj_E) {
							p_obj_E.printStackTrace();
						}

						try {
							int_Sec_DownPayment = Integer.parseInt(str_Sec_DP);
						} catch (Exception exp) {
							exp.printStackTrace();
						}

						try {
							int_Sec_NoOfInstallments = Integer.parseInt(str_Sec_Inst);
						} catch (Exception exp) {
							exp.printStackTrace();
						}

						try {
							dbl_Sec_AmountPerInstallment = Double.parseDouble(str_Sec_AmountInst);
						} catch (Exception exp) {
							exp.printStackTrace();
						}

						dbl_Sec_CalTotalSec = (double)int_Sec_DownPayment + (double)int_Sec_NoOfInstallments * dbl_Sec_AmountPerInstallment;
						int Tarrif_Code = 0;
						String Query = "select TRF_CODE from tbl_md_TARIFFS where TRF_ID=" + int_TrfID;
						p_obj_UserData.prt_vid_setQuery(Query);
						if (p_obj_UserData.pbl_bln_executeQuery(1) != null) {
							Tarrif_Code = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
						}

						if (char_AppNo_Letter == 'S' && int_Sec_NoOfInstallments != 6) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2135);
							al_ErrorList.add(2135);
						} else if (char_AppNo_Letter == 'S' && Tarrif_Code != 10 && Tarrif_Code != 11 && Tarrif_Code != 12 && Tarrif_Code != 13 && Tarrif_Code != 14) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2160);
							al_ErrorList.add(2160);
						} else if (char_AppNo_Letter == 'S' && int_Sec_DownPayment != int_Sec_Total / 2) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2161);
							al_ErrorList.add(2161);
						} else if ((double)int_Sec_Total - dbl_Sec_CalTotalSec >= (double)1.0F || dbl_Sec_CalTotalSec - (double)int_Sec_Total >= (double)1.0F) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2121);
							al_ErrorList.add(2121);
						}
					} else {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2064);
						al_ErrorList.add(2064);
					}

					if (str_Sec_DP_Date != null && !str_Sec_DP_Date.trim().equals("")) {
						SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
						Date S_Date = format.parse(str_Sec_DP_Date, new ParsePosition(0));
						cls_CapitalCostDate obj_CC_Date = new cls_CapitalCostDate(new java.sql.Date(S_Date.getTime()));
						int int_CCDate_Result = obj_CC_Date.pbl_int_PerformCheck(new java.sql.Date(AppDate.getTime()));
						if (int_CCDate_Result != 0) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2138);
							al_ErrorList.add(2138);
						}
					}

					if (str_Sec_Bank == null || str_Sec_Bank.trim().equals("")) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2132);
						al_ErrorList.add(2132);
					}

					String Query = "insert into TBL_BILLINSTALLMENT(UBI_DOC_ID_REF,UBI_DOWNPAYMENT,UBI_NOOFINSTALLMENT,UBI_AMOUNTPERINSTALLMENTS,UBI_PAYMENTDATE,UBI_BB_ID_REF,UBI_INSTALLMENTTYPE,UBI_VERSION) values(" + int_NextDocID + "," + p_obj_UserData.pbl_str_getData("act_capitalcost", "DOWNPAYMENT_S") + "," + p_obj_UserData.pbl_str_getData("act_capitalcost", "INSTALLMENT_S") + "," + p_obj_UserData.pbl_str_getData("act_capitalcost", "AMOUNTPERINSTALLMENT_S") + "," + "to_date('" + p_obj_UserData.pbl_str_getData("act_capitalcost", "DOWNPAYMENTDATE_S") + "','YYYY-MM-DD')," + p_obj_UserData.pbl_str_getData("act_capitalcost", "BANKCODE_S") + "," + "13," + int_Version + ")";
					this.m_obj_OC_Queries.add(Query);
				}

				double int_Load_Option = (double)-1.0F;
				if ((double)-1.0F != dbl_Load) {
					int_Load_Option = dbl_Load;
				}

				int int_Meter_Type = 0;
				if (int_CType != 2 && int_CType != 3) {
					if (int_CType == 1) {
						String str_MeterType_Query = "SELECT * FROM generalmeters WHERE newactivation_id=" + this.m_int_recID + " order by METER_SEQ_NO";
						p_obj_UserData.pbl_bln_addNewTable("generalmetersMT", str_MeterType_Query);

						while(p_obj_UserData.pbl_bln_isNextRowAvailable("generalmetersMT")) {
							String str_MT_ID = p_obj_UserData.pbl_str_getData("generalmetersMT", "METERCODE");
							String str_MF = p_obj_UserData.pbl_str_getData("generalmetersMT", "MULTIPLYFACTOR");
							String str_MT_Query = "select max(MT_VoltsPhaseWires) from TBL_MD_METERTYPES where MT_METERCODE= case when length(" + str_MT_ID + ") = 8 then substr(" + str_MT_ID + ",3,8) else substr(" + str_MT_ID + ",2,8) end AND MT_MULTIPLYINGFACTORTYPE = '" + str_MF + "' ";
							int int_PhaseType = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(str_MT_Query);
							if (1 == int_PhaseType || 2 == int_PhaseType) {
								int_Meter_Type = 1;
							}
						}
					}
				} else {
					String str_MeterType_Query = "SELECT * FROM industrialmeters WHERE newactivation_id=" + this.m_int_recID + " order by METER_SEQ_NO";
					p_obj_UserData.pbl_bln_addNewTable("industrialmetersMT", str_MeterType_Query);

					while(p_obj_UserData.pbl_bln_isNextRowAvailable("industrialmetersMT")) {
						String str_MT_ID = p_obj_UserData.pbl_str_getData("industrialmetersMT", "METERCODE");
						String str_MF = p_obj_UserData.pbl_str_getData("industrialmetersMT", "MULTIPLYFACTOR");
						String str_MT_Query = "select max(MT_VoltsPhaseWires) from TBL_MD_METERTYPES where MT_METERCODE=case when length(" + str_MT_ID + ") = 8 then substr(" + str_MT_ID + ",3,8) else substr(" + str_MT_ID + ",2,8) end AND MT_MULTIPLYINGFACTORTYPE = '" + str_MF + "' ";
						int int_PhaseType = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(str_MT_Query);
						if (1 == int_PhaseType || 2 == int_PhaseType) {
							int_Meter_Type = 1;
						}
					}
				}

				int int_AppNo_Alpha = -1;
				if (char_AppNo_Letter != ' ') {
					if ('W' == char_AppNo_Letter) {
						int_AppNo_Alpha = 0;
					} else if ('S' == char_AppNo_Letter) {
						int_AppNo_Alpha = 1;
					} else {
						int_AppNo_Alpha = 2;
					}
				}

				double dbl_CalculatedSec = (double)-1.0F;
				if (-1 != int_TrfCode && (double)-1.0F != int_Load_Option && -1 != int_Meter_Type && -1 != int_SeasonCode && -1 != int_RUCode && -1 != int_AppNo_Alpha) {
					pbl_cls_SecurityAmount obj_SecCheck = new pbl_cls_SecurityAmount();
					String str_Output_BL = obj_SecCheck.pbl_str_GetSecurityBL(int_TrfCode, int_Load_Option, int_Meter_Type, int_SeasonCode, int_RUCode, int_AppNo_Alpha);
					if (str_Output_BL.equals("NP")) {
					} else {
						dbl_CalculatedSec = obj_SecCheck.pbl_str_GetSecurityAmount(str_Output_BL, int_Load_Option, BillCyc_ID);
						dbl_CalculatedSec = (double)Math.round(dbl_CalculatedSec);
						if (dbl_CalculatedSec == (double)-1.0F) {
						} else if (dbl_CalculatedSec == (double)-2.0F) {
						} else if (dbl_CalculatedSec == (double)-3.0F) {
							if (str_IsSecurity != null && str_IsSecurity.equalsIgnoreCase("Y")) {
								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2117);
								al_ErrorList.add(2117);
							}
						} else {
							if (char_AppNo_Letter != 'W' && dbl_CalculatedSec != (double)int_Sec_Total) {
								str_ErrorList = str_ErrorList + "\nError Code (2118) : Total Security Amount must be  equal to  " + dbl_CalculatedSec;
								al_ErrorList.add(2118);
							}
						}
					}
				}
			}
		} else {
			if (str_BG_Amount != null && !str_BG_Amount.trim().equals("")) {
				if (str_BG_StartDate != null && !str_BG_StartDate.trim().equals("")) {
					SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
					Date S_Date = format.parse(str_BG_StartDate, new ParsePosition(0));
					cls_CapitalCostDate obj_CC_Date = new cls_CapitalCostDate(new java.sql.Date(S_Date.getTime()));
					int int_CCDate_Result = obj_CC_Date.pbl_int_PerformCheck(new java.sql.Date(AppDate.getTime()));
					if (int_CCDate_Result != 0) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2306);
						al_ErrorList.add(2306);
					}
				}

				int hasDate = 1;
				if (str_BG_StartDate == null || str_BG_StartDate.trim().equals("")) {
					hasDate = 0;
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2305);
					al_ErrorList.add(2305);
				}

				if (str_BG_ExpiryDate == null || str_BG_ExpiryDate.trim().equals("")) {
					hasDate = 0;
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2308);
					al_ErrorList.add(2308);
				}

				if (hasDate == 1) {
					String[] firstDate = str_BG_StartDate.split("-");
					String[] secondDate = str_BG_ExpiryDate.split("-");
					int[] days = new int[]{31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
					int newyear = -1;
					int newmonth = -1;
					int newday = -1;
					int day1 = Integer.parseInt(firstDate[2]);
					int month1 = Integer.parseInt(firstDate[1]);
					int year1 = Integer.parseInt(firstDate[0]);
					int day2 = Integer.parseInt(secondDate[2]);
					int month2 = Integer.parseInt(secondDate[1]);
					int year2 = Integer.parseInt(secondDate[0]);
					newyear = year1 + 3;
					newmonth = month1;
					if (day1 == 1) {
						newmonth = month1 - 1;
						if (newmonth < 1) {
							newmonth = 12;
							--year1;
						}

						newday = days[newmonth];
					} else {
						newday = day1 - 1;
					}

					if (year2 == newyear) {
						if (month2 == newmonth) {
							if (day2 == newday) {
							} else {
							}
						} else {
						}
					} else {
					}

					if (str_CResult.equals("0")) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2315);
						al_ErrorList.add(2315);
						str_ErrorList = str_ErrorList + " Expiry Date should be " + newday + "-" + newmonth + "-" + newyear;
					}
				}

				if (str_BG_Bank == null || str_BG_Bank.trim().equals("")) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2307);
					al_ErrorList.add(2307);
				}

				try {
					int_BG_Total = Integer.parseInt(str_BG_Amount);
				} catch (Exception p_obj_E) {
					p_obj_E.printStackTrace();
				}

				double int_Load_Option = (double)-1.0F;
				if ((double)-1.0F != dbl_Load) {
					int_Load_Option = dbl_Load;
				}

				int int_Meter_Type = 0;
				if (int_CType != 2 && int_CType != 3) {
					if (int_CType == 1) {
						String str_MeterType_Query = "SELECT * FROM generalmeters WHERE newactivation_id=" + this.m_int_recID;
						p_obj_UserData.pbl_bln_addNewTable("generalmetersMT", str_MeterType_Query);

						while(p_obj_UserData.pbl_bln_isNextRowAvailable("generalmetersMT")) {
							String str_MT_ID = p_obj_UserData.pbl_str_getData("generalmetersMT", "METERCODE");
							String str_MF = p_obj_UserData.pbl_str_getData("generalmetersMT", "MULTIPLYFACTOR");
							String str_MT_Query = "select max(MT_VoltsPhaseWires) from TBL_MD_METERTYPES where MT_METERCODE= case when length(" + str_MT_ID + ") = 8 then substr(" + str_MT_ID + ",3,8) else substr(" + str_MT_ID + ",2,8) end AND MT_MULTIPLYINGFACTORTYPE = '" + str_MF + "' ";
							int int_PhaseType = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(str_MT_Query);
							if (1 == int_PhaseType || 2 == int_PhaseType) {
								int_Meter_Type = 1;
							}
						}
					}
				} else {
					String str_MeterType_Query = "SELECT * FROM industrialmeters WHERE newactivation_id=" + this.m_int_recID;
					p_obj_UserData.pbl_bln_addNewTable("industrialmetersMT", str_MeterType_Query);

					while(p_obj_UserData.pbl_bln_isNextRowAvailable("industrialmetersMT")) {
						String str_MT_ID = p_obj_UserData.pbl_str_getData("industrialmetersMT", "METERCODE");
						String str_MF = p_obj_UserData.pbl_str_getData("industrialmetersMT", "MULTIPLYFACTOR");
						String str_MT_Query = "select max(MT_VoltsPhaseWires) from TBL_MD_METERTYPES where MT_METERCODE=case when length(" + str_MT_ID + ") = 8 then substr(" + str_MT_ID + ",3,8) else substr(" + str_MT_ID + ",2,8) end AND MT_MULTIPLYINGFACTORTYPE = '" + str_MF + "' ";
						int int_PhaseType = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(str_MT_Query);
						if (1 == int_PhaseType || 2 == int_PhaseType) {
							int_Meter_Type = 1;
						}
					}
				}

				int int_AppNo_Alpha = -1;
				if (char_AppNo_Letter != ' ') {
					if ('W' == char_AppNo_Letter) {
						int_AppNo_Alpha = 0;
					} else if ('S' == char_AppNo_Letter) {
						int_AppNo_Alpha = 1;
					} else {
						int_AppNo_Alpha = 2;
					}
				}

				double dbl_CalculatedBG = (double)-1.0F;
				if (-1 != int_TrfCode && (double)-1.0F != int_Load_Option && -1 != int_Meter_Type && -1 != int_SeasonCode && -1 != int_RUCode && -1 != int_AppNo_Alpha) {
					pbl_cls_SecurityAmount obj_SecCheck = new pbl_cls_SecurityAmount();
					String str_Output_BL = obj_SecCheck.pbl_str_GetSecurityBL(int_TrfCode, int_Load_Option, int_Meter_Type, int_SeasonCode, int_RUCode, int_AppNo_Alpha);
					if (str_Output_BL.equals("NP")) {
					} else {
						dbl_CalculatedBG = obj_SecCheck.pbl_str_GetSecurityAmount(str_Output_BL, int_Load_Option, BillCyc_ID);
						dbl_CalculatedBG = (double)Math.round(dbl_CalculatedBG);
						if (dbl_CalculatedBG == (double)-1.0F) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2319);
							al_ErrorList.add(2319);
						} else if (dbl_CalculatedBG == (double)-2.0F) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2320);
							al_ErrorList.add(2320);
						} else if (dbl_CalculatedBG == (double)-3.0F) {
							if (str_IsBankGuarantee != null && str_IsBankGuarantee.equalsIgnoreCase("Y")) {
								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2309);
								al_ErrorList.add(2309);
							}
						} else {
							if ((long)dbl_CalculatedBG != (long)int_BG_Total) {
								str_ErrorList = str_ErrorList + "\nError Code (2304) : Total Bank Guarantee Amount must be equal to " + (long)dbl_CalculatedBG;
								al_ErrorList.add(2304);
							}
						}
					}
				}
			} else {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2303);
				al_ErrorList.add(2303);
			}

			this.m_str_BG_Query = "Insert into tbl_BANKGURANTEE (BG_DOC_ID_REF,BG_CUST_ID_REF,BG_APPNO_APLHACHAR_OLD,BG_BANK_NAME,BG_AMOUNT,BG_START_DATE,BG_EXPIRY_DATE,BG_VERSION) Values(" + int_NextDocID + "," + "0,'" + char_AppNo_Letter + "'," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("ACT_BANKGURANTEE", "BANK_NAME")) + "," + p_obj_UserData.pbl_str_getData("ACT_BANKGURANTEE", "AMOUNT") + "," + " case when " + p_obj_UserData.pbl_str_getData("ACT_BANKGURANTEE", "START_DATE") + " is null then null else to_date('" + p_obj_UserData.pbl_str_getData("ACT_BANKGURANTEE", "START_DATE") + "','YYYY-MM-DD') end," + " case when " + p_obj_UserData.pbl_str_getData("ACT_BANKGURANTEE", "EXPIRY_DATE") + " is null then null else to_date('" + p_obj_UserData.pbl_str_getData("ACT_BANKGURANTEE", "EXPIRY_DATE") + "','YYYY-MM-DD') end," + int_Version + ")";
			this.m_obj_OC_Queries.add(this.m_str_BG_Query);
		}
	}
}
