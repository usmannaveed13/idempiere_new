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
 * decompiled lines 2908-3387 of the deployed Compiere.jar class (2026-09-11; E:\lesco source is older, see {@link ActivationSubmit}).
 * <p>
 * Tab "No of Meters" (act_noofmeters): number of meters / time slices, net metering (FNC_NETMETERING_IN_NC, FNC_GEN_CHECK_STR,
 * TBL_NMADVANCEUNITS insert), EV charging station (tariff 63, TBL_EVCS_DETAILS insert) and tab "General Meters" (generalmeters):
 * feeder / transformer / meter no (Fnc_check_meter_InErp, tbl_md_customermeterdetails) / location / manufacturer / meter code / range
 * / reading, tbl_meterdetails inserts.
 * <p>
 * Same checks, order, SQL text and error codes as Compiere. The top-level locals of the Compiere method that later parts read are
 * fields here (the method is split over the ActivationValidate* classes, one class per part of the window, each extending the
 * previous one). Unused-looking assignments, empty branches and catch blocks are kept as in Compiere.
 */
@SuppressWarnings({ "unused", "deprecation", "removal" })
public abstract class ActivationValidateMeters extends ActivationValidateCharges {

	protected int int_NoOfMeters;
	protected String str_MeterSeqNo;
	protected String str_Feeder;
	protected String str_MeterNo;
	protected String str_Loc;
	protected String str_Manf;
	protected String str_MCode_CMB;
	protected String str_MF;
	protected String str_MR;
	protected String str_InitialMR;
	protected String str_distTransformer;
	protected String feeder;
	protected int int_GMCounter;
	protected int result1;
	protected int int_f_count;

	/** Compiere pbl_bln_ValidateActivation, decompiled lines 2908-3387 */
	protected void pvt_vid_ValidateMeters(pbl_cls_ConnectionActivationDocument p_obj_UserData, int int_ParentLink_ID) throws Exception {
		int_NoOfMeters = 0;
		if (str_NoOfMeters != null && !str_NoOfMeters.trim().equals("")) {
			try {
				int_NoOfMeters = Integer.parseInt(str_NoOfMeters);
			} catch (Exception p_obj_E) {
				p_obj_E.printStackTrace();
			}

			if (!str_ISNETMETERING.equals("Y")) {
				str_ISNETMETERING = "N";
			}

			if (-1 != int_NoOfTimeSlices && !str_ISNETMETERING.equals("Y")) {
				if (1 == int_NoOfTimeSlices) {
					if (int_NoOfMeters < 1 || int_NoOfMeters > 4) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2017);
						al_ErrorList.add(2017);
					}
				} else if (int_NoOfMeters != int_NoOfTimeSlices) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2018);
					al_ErrorList.add(2018);
				}
			}
		} else {
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2066);
			al_ErrorList.add(2066);
		}

		str_MeterSeqNo = null;
		str_Feeder = null;
		str_MeterNo = null;
		str_Loc = null;
		str_Manf = null;
		str_MCode_CMB = null;
		str_MF = null;
		str_MR = null;
		str_InitialMR = null;
		str_distTransformer = null;
		feeder = null;
		int_GMCounter = 0;
		result1 = 0;
		if (str_ISNETMETERING.equals("Y")) {
			String str_return = p_obj_UserData.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_NETMETERING_IN_NC(" + this.m_int_recID + " , " + int_TrfID + " , " + int_BID + " , " + dbl_Load + "   ) }");
			if (isNumericString(str_return)) {
				result1 = Integer.parseInt(str_return);
				if (result1 == 2582) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2582);
					al_ErrorList.add(2582);
				}

				if (result1 == 2583) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2583);
					al_ErrorList.add(2583);
				}

				if (result1 == 2584) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2584);
					al_ErrorList.add(2584);
				}

				if (result1 == 2585) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2585);
					al_ErrorList.add(2585);
				}

				if (result1 == 2586) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2586);
					al_ErrorList.add(2586);
				}

				if (result1 == 2576) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2576);
					al_ErrorList.add(2576);
				}

				if (result1 == 2594) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2594);
					al_ErrorList.add(2594);
				}

				if (result1 == 2595) {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2595);
					al_ErrorList.add(2595);
				}
			}

			String str_return4 = p_obj_UserData.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_GEN_CHECK_STR(" + this.m_int_recID + " , 3 , " + this.m_User_ID + "  ) }");
			if (!str_return4.equals("1")) {
				str_ErrorList = str_ErrorList + "\n" + str_return4;
			}

			String Query = " insert into TBL_NMADVANCEUNITS ( \n NM_CUST_ID_REF, NM_BALANCEUNITS, NM_PERIOD, NM_BALANCEUNITS_PEAK, MD_SANCTION_DG_CAPACITY,  \n MD_DATE_OF_COMMISSIONING, NM_DOC_ID_REF, NM_TIMESTAMP, NM_DATE_OF_EXPIRY, NM_EXPORTMDI, NM_BILLEDUNITS_OP,  \n NM_BILLEDUNITS_P, NM_NETMETERING_FLAG, NM_EXP_CREDIT, NM_EXP_ITAX , NM_VERSION,NM_ACTION , REMARKS  ,NM_APPLICATION_DATE,NM_AGREEMENT_DATE ,NM_LICENSE_DATE ,NM_CONCURRENCE_NO ,NM_ISSUANCE_DN_DATE ,NM_PAYMENT_DN_DATE ,NM_METER_INSTALLATION_DATE) SELECT  \n 0  , 0,0,0 , \n DT_LOAD  ,COMMISSIONINGDATE  , " + int_NextDocID + " , SYSDATE , \n" + " COMMISSIONINGDATE+1835  " + " ,0,0,0, \n" + " 2, 0,0 ," + int_Version + " ,5 , NULL  " + ",APPLICATION_DATE,AGREEMENT_DATE ,LECENSE_DATE ,CONCURRENCE_NO ,ISSUANCE_DN_DATE ," + " PAYMENT_DN_DATE ,METER_INSTALLATION_DATE" + " FROM act_noofmeters WHERE NEWACTIVATION_ID = " + this.m_int_recID;
			this.m_obj_OC_Queries.add(Query);
		}

		if (int_TrfID == 63) {
			String chargerType = p_obj_UserData.pbl_str_getData("NEWACTIVATION", "CHARGER_TYPE");
			String chargerLevel = p_obj_UserData.pbl_str_getData("NEWACTIVATION", "CHARGER_LEVEL");
			String chargerCapacity = p_obj_UserData.pbl_str_getData("NEWACTIVATION", "CHARGER_CAPACITY");
			String noOfGuns = p_obj_UserData.pbl_str_getData("NEWACTIVATION", "NO_OF_GUNS");
			String neecaReference = p_obj_UserData.pbl_str_getData("NEWACTIVATION", "NEECA_REFERENCE_NUMBER");
			String authorizationDate = p_obj_UserData.pbl_str_getData("NEWACTIVATION", "AUTHORIZATION_DATE");
			String validityUpto = p_obj_UserData.pbl_str_getData("NEWACTIVATION", "VALIDITY_UPTO");
			String stationType = p_obj_UserData.pbl_str_getData("NEWACTIVATION", "STATION_TYPE");
			if (!this.isNullOrEmpty(chargerType) && !this.isNullOrEmpty(chargerLevel) && !this.isNullOrEmpty(chargerCapacity) && !this.isNullOrEmpty(noOfGuns) && !this.isNullOrEmpty(neecaReference) && !this.isNullOrEmpty(authorizationDate) && !this.isNullOrEmpty(validityUpto) && !this.isNullOrEmpty(stationType)) {
				String Query_ev = "INSERT INTO TBL_EVCS_DETAILS (UEV_VERSION,UEV_CUST_ID_REF,UEV_CHARGER_TYPE,UEV_CHARGER_LEVEL,UEV_CHARGER_CAPACITY,  UEV_NO_OF_GUNS,UEV_NEECA_REFERENCE_NUMBER,UEV_AUTHORIZATION_DATE,UEV_VALIDITY_UPTO,  UEV_STATION_TYPE,UEV_DOC_ID_REF ) VALUES (" + int_Version + ",0, " + this.getSQLStringValue(chargerType) + ", " + this.getSQLNumberValue(chargerLevel) + ", " + this.getSQLNumberValue(chargerCapacity) + ", " + this.getSQLNumberValue(noOfGuns) + ", " + this.getSQLStringValue(neecaReference) + ", " + this.getSQLDateValue(authorizationDate) + ", " + this.getSQLDateValue(validityUpto) + ", " + this.getSQLNumberValue(stationType) + ", " + int_NextDocID + ")";
				this.m_obj_OC_Queries.add(Query_ev);
			} else {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2262);
				al_ErrorList.add(2262);
			}
		}

		int_f_count = 0;
		if (int_CType == 1) {
			String str_f_count = "select count(distinct FEEDER) From generalmeters WHERE newactivation_id=" + this.m_int_recID;
			p_obj_UserData.prt_vid_setQuery(str_f_count);
			int_f_count = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
			if (int_f_count > 1) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2249);
				al_ErrorList.add(2249);
			}

			String str_SelectGMQuery = "SELECT * FROM generalmeters WHERE newactivation_id=" + this.m_int_recID + " order by METER_SEQ_NO";
			p_obj_UserData.pbl_bln_addNewTable("generalmeters", str_SelectGMQuery);

			while(p_obj_UserData.pbl_bln_isNextRowAvailable("generalmeters")) {
				boolean bln_IsFirstError = true;
				String str_Header_MeterError = "\nError List for Meter No " + p_obj_UserData.pbl_str_getData("generalmeters", "METER_SEQ_NO");
				String str_NewAct_ID = p_obj_UserData.pbl_str_getData("generalmeters", "NEWACTIVATION_ID");
				int int_NewAct_ID = Integer.parseInt(str_NewAct_ID);
				if (int_NewAct_ID == this.m_int_recID) {
					++int_GMCounter;
					str_MeterSeqNo = p_obj_UserData.pbl_str_getData("generalmeters", "METER_SEQ_NO");
					int int_SetNo = Integer.parseInt(str_MeterSeqNo);
					if (int_SetNo <= int_NoOfMeters) {
						str_Feeder = p_obj_UserData.pbl_str_getData("generalmeters", "FEEDER");
						str_distTransformer = p_obj_UserData.pbl_str_getData("generalmeters", "DISTTRANSFORMER");
						str_MeterNo = p_obj_UserData.pbl_str_getData("generalmeters", "METERNUMBER");
						str_Loc = p_obj_UserData.pbl_str_getData("generalmeters", "LOCATION");
						str_Manf = p_obj_UserData.pbl_str_getData("generalmeters", "MANUFACTURER");
						str_MCode_CMB = p_obj_UserData.pbl_str_getData("generalmeters", "METERCODE");
						str_MF = p_obj_UserData.pbl_str_getData("generalmeters", "MULTIPLYFACTOR");
						str_MR = p_obj_UserData.pbl_str_getData("generalmeters", "METERRANGE");
						str_InitialMR = p_obj_UserData.pbl_str_getData("generalmeters", "INITIALMR");
						String str_MCode = "";
						String METERCODE = "";
						feeder = str_Feeder;
						String Query = "select MT_METERCODE from AVU_METERCODE_LIST where MT_VIEW_ID=" + str_MCode_CMB;
						ResultSet rst_RS = pbl_stc_rst_executeQuery(Query);

						try {
							if (rst_RS.next()) {
								METERCODE = rst_RS.getString("MT_METERCODE");
							} else {
							}
						} catch (Exception p_obj_ex) {
							p_obj_ex.printStackTrace();
						}

						String query_mc = "SELECT mt_id FROM tbl_md_metertypes inner join tbl_md_metertypedetails on MTD_MT_ID_REF = MT_ID WHERE MT_METERCODE = '" + METERCODE + "'" + " AND MT_MANUF_ID_REF = '" + str_Manf + "'" + " AND MT_METERRANGE = '" + str_MR + "'" + " AND MTD_MULTIPLYINGFACTORVALUE = '" + str_MF + "'";
						rst_RS = pbl_stc_rst_executeQuery(query_mc);

						try {
							if (rst_RS.next()) {
								str_MCode = rst_RS.getString("MT_ID");
							} else {
							}
						} catch (Exception p_obj_ex) {
							p_obj_ex.printStackTrace();
						}

						if (str_Feeder != null && !str_Feeder.trim().equals("")) {
							int int_FeederCode = Integer.parseInt(str_Feeder);
							cls_Feeder obj_Feeder = new cls_Feeder(int_FeederCode, int_OUID);
							int int_result = obj_Feeder.pbl_int_CheckFeederExistence();
							if (int_result != 0) {
								if (bln_IsFirstError) {
									str_ErrorList = str_ErrorList + str_Header_MeterError;
									bln_IsFirstError = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
								al_ErrorList.add(int_result);
							}

							int int_F_OU_ID_REF = -1;
							String FQuery = "select F_OU_ID_REF from TBL_MD_FEEDERS where F_ID=" + int_FeederCode;
							ResultSet rst_RS_F = pbl_stc_rst_executeQuery(FQuery);

							try {
								if (rst_RS_F.next()) {
									int_F_OU_ID_REF = Integer.parseInt(rst_RS_F.getString("F_OU_ID_REF"));
								} else {
								}
							} catch (Exception p_obj_ex) {
								p_obj_ex.printStackTrace();
							}

							if (int_F_OU_ID_REF != int_OUID) {
								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2326);
								al_ErrorList.add(2326);
							}

							if (str_distTransformer != null && !str_distTransformer.trim().equals("")) {
								int int_distTransformer = Integer.parseInt(str_distTransformer);
								cls_Transformer obj_Transformer = new cls_Transformer(int_distTransformer);
								int_result = obj_Feeder.pbl_int_CheckFeederExistence();
								if (int_result != 0) {
									if (bln_IsFirstError) {
										str_ErrorList = str_ErrorList + str_Header_MeterError;
										bln_IsFirstError = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
									al_ErrorList.add(int_result);
								}

								if (obj_Transformer.pbl_int_getFeeder() != int_FeederCode) {
									if (bln_IsFirstError) {
										str_ErrorList = str_ErrorList + str_Header_MeterError;
										bln_IsFirstError = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2163);
									al_ErrorList.add(2163);
								}
							} else {
								if (bln_IsFirstError) {
									str_ErrorList = str_ErrorList + str_Header_MeterError;
									bln_IsFirstError = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2164);
								al_ErrorList.add(2164);
							}
						} else {
							if (bln_IsFirstError) {
								str_ErrorList = str_ErrorList + str_Header_MeterError;
								bln_IsFirstError = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2069);
							al_ErrorList.add(2069);
						}

						if (str_MeterNo == null || str_MeterNo.trim().equals("")) {
							if (bln_IsFirstError) {
								str_ErrorList = str_ErrorList + str_Header_MeterError;
								bln_IsFirstError = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2070);
							al_ErrorList.add(2070);
						}

						int result = 0;
						if (!str_ISNETMETERING.equals("Y")) {
							String str_return = p_obj_UserData.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call Fnc_check_meter_InErp(1,'" + str_MeterNo + "' , 0 ,'" + str_ERP_TRACKING_NO + "' , " + this.m_int_recID + "  ) }");
							if (isNumericString(str_return)) {
								result = Integer.parseInt(str_return);
								if (result == 2581) {
									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2581);
									al_ErrorList.add(2581);
								}

								if (result == 2580) {
									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2580);
									al_ErrorList.add(2580);
								}
							}
						}

						p_obj_UserData.prt_vid_setQuery(" SELECT COUNT(*)  FROM tbl_md_customermeterdetails WHERE CMD_MANUF_ID_REF = " + str_Manf + " and  cmd_meterstatus >=0 AND cmd_meternumber = '" + str_MeterNo + "' ");
						int int_count = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
						if (int_count > 0) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2587);
							al_ErrorList.add(2587);
						}

						if (str_Loc != null && !str_Loc.trim().equals("")) {
							int int_LocCode = Integer.parseInt(str_Loc);
							cls_Location obj_Loc = new cls_Location(int_LocCode);
							int int_result = obj_Loc.pbl_int_CheckLocationExistence();
							if (int_result != 0) {
								if (bln_IsFirstError) {
									str_ErrorList = str_ErrorList + str_Header_MeterError;
									bln_IsFirstError = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
								al_ErrorList.add(int_result);
							}
						} else {
							if (bln_IsFirstError) {
								str_ErrorList = str_ErrorList + str_Header_MeterError;
								bln_IsFirstError = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2072);
							al_ErrorList.add(2072);
						}

						int int_ManufCode = -1;
						if (str_Manf != null && !str_Manf.trim().equals("")) {
							int_ManufCode = Integer.parseInt(str_Manf);
							cls_Manufacturer obj_Manuf = new cls_Manufacturer(int_ManufCode);
							int int_result = obj_Manuf.pbl_int_CheckManufacturerExistence();
							if (int_result != 0) {
								if (bln_IsFirstError) {
									str_ErrorList = str_ErrorList + str_Header_MeterError;
									bln_IsFirstError = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
								al_ErrorList.add(int_result);
							}
						} else {
							if (bln_IsFirstError) {
								str_ErrorList = str_ErrorList + str_Header_MeterError;
								bln_IsFirstError = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2074);
							al_ErrorList.add(2074);
						}

						int int_MF = -1;
						if (str_MF != null && !str_MF.trim().equals("")) {
							int_MF = Integer.parseInt(str_MF);
						} else {
							if (bln_IsFirstError) {
								str_ErrorList = str_ErrorList + str_Header_MeterError;
								bln_IsFirstError = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2079);
							al_ErrorList.add(2079);
						}

						if (str_MCode != null && !str_MCode.trim().equals("")) {
							int int_MeterTypeID = Integer.parseInt(str_MCode);
							cls_MeterType obj_MT = new cls_MeterType(int_MeterTypeID);
							int int_result = obj_MT.pbl_int_CheckMeterTypeExistence();
							if (int_result != 0) {
								if (bln_IsFirstError) {
									str_ErrorList = str_ErrorList + str_Header_MeterError;
									bln_IsFirstError = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
								al_ErrorList.add(int_result);
							} else if (-1 != int_ManufCode) {
								int_result = obj_MT.pbl_int_MatchMeterCodeWithManuf(int_ManufCode);
								if (int_result != 0) {
									if (bln_IsFirstError) {
										str_ErrorList = str_ErrorList + str_Header_MeterError;
										bln_IsFirstError = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
									al_ErrorList.add(int_result);
								}

								if (-1 != int_MF) {
									int_result = obj_MT.pbl_int_MatchMeterCodeWithMF((double)int_MF);
									if (int_result != 0) {
										if (bln_IsFirstError) {
											str_ErrorList = str_ErrorList + str_Header_MeterError;
											bln_IsFirstError = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
										al_ErrorList.add(int_result);
									}
								}
							}
						} else {
							if (bln_IsFirstError) {
								str_ErrorList = str_ErrorList + str_Header_MeterError;
								bln_IsFirstError = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2078);
							al_ErrorList.add(2078);
						}

						int int_MRange = -1;
						if (str_MR != null && !str_MR.trim().equals("")) {
							int_MRange = Integer.parseInt(str_MR);
						} else {
							if (bln_IsFirstError) {
								str_ErrorList = str_ErrorList + str_Header_MeterError;
								bln_IsFirstError = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2081);
							al_ErrorList.add(2081);
						}

						if (str_InitialMR != null && !str_InitialMR.trim().equals("")) {
							double int_MR = Double.parseDouble(str_InitialMR);
							if (-1 != int_MRange) {
								double dbl_No = Math.pow((double)10.0F, new Double((double)int_MRange));
								if (int_MR >= dbl_No) {
									if (bln_IsFirstError) {
										str_ErrorList = str_ErrorList + str_Header_MeterError;
										bln_IsFirstError = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2083);
									al_ErrorList.add(2083);
								}
							}
						} else {
							if (bln_IsFirstError) {
								str_ErrorList = str_ErrorList + str_Header_MeterError;
								bln_IsFirstError = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2082);
							al_ErrorList.add(2082);
						}

						String str_Meter_Query = "insert into tbl_meterdetails (UCMD_DOC_ID_REF,UCMD_CMD_ID_REF,UCMD_CUST_ID_REF,UCMD_SETNO,UCMD_METERCATEGORY,UCMD_F_ID_REF,UCMD_DT_ID_REF,UCMD_METERNUMBER,UCMD_ML_ID_REF,UCMD_MANUF_ID_REF,UCMD_MT_ID_REF,UCMD_MULTIPLYINGFACTOR,UCMD_METERRANGE,UCMD_PRESENTREADING,UCMD_ISCOMBO,UCMD_KVARHCODE,UCMD_RESETNO,UCMD_METERSTATUS,UCMD_VERSION) values(" + int_NextDocID + "," + "0," + "0," + int_SetNo + "," + "1," + str_Feeder + "," + str_distTransformer + "," + this.pvt_MakeQueryValue(str_MeterNo) + "," + str_Loc + "," + str_Manf + "," + str_MCode + "," + str_MF + "," + str_MR + "," + this.pvt_NullToZero(str_InitialMR) + "," + "0," + "0," + "0," + "0," + int_Version + ")";
						this.m_obj_Meters_Queries.add(str_Meter_Query);
					}
				}
			}

			if (int_GMCounter != int_NoOfMeters) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2089);
				al_ErrorList.add(2089);
			}
		}
	}
}
