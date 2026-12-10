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
 * decompiled lines 3388-4204 of the deployed Compiere.jar class (2026-09-11; E:\lesco source is older, see {@link ActivationSubmit}).
 * <p>
 * Tab "Industrial Meters" (industrialmeters): per set the KWH meter and the KVARH / MDI meters (combo meters must match the KWH
 * meter), tbl_meterdetails inserts.
 * <p>
 * Same checks, order, SQL text and error codes as Compiere. The top-level locals of the Compiere method that later parts read are
 * fields here (the method is split over the ActivationValidate* classes, one class per part of the window, each extending the
 * previous one). Unused-looking assignments, empty branches and catch blocks are kept as in Compiere.
 */
@SuppressWarnings({ "unused", "deprecation", "removal" })
public abstract class ActivationValidateIndMeters extends ActivationValidateMeters {

	protected int int_IndSetCounter;
	protected int result2;
	protected String str_return2;

	/** Compiere pbl_bln_ValidateActivation, decompiled lines 3388-4204 */
	protected void pvt_vid_ValidateIndMeters(pbl_cls_ConnectionActivationDocument p_obj_UserData, int int_ParentLink_ID) throws Exception {
		int_IndSetCounter = 0;
		if (int_CType == 2 || int_CType == 3) {
			String str_f_count = "SELECT COUNT ( DISTINCT FEEDER) FROM INDUSTRIALMETERS WHERE newactivation_id=" + this.m_int_recID;
			p_obj_UserData.prt_vid_setQuery(str_f_count);
			int_f_count = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
			if (int_f_count > 1) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2249);
				al_ErrorList.add(2249);
			}

			String str_SelectQuery = "SELECT * FROM industrialmeters WHERE newactivation_id=" + this.m_int_recID + " order by setno,metertype";
			if (p_obj_UserData.pbl_bln_addNewTable("industrialmeters", str_SelectQuery)) {
				while(p_obj_UserData.pbl_bln_isNextRowAvailable("industrialmeters")) {
					String str_SetNo = p_obj_UserData.pbl_str_getData("industrialmeters", "SETNO");
					String str_IsCombo = p_obj_UserData.pbl_str_getData("industrialmeters", "ISCOMBO");
					String str_MeterType = p_obj_UserData.pbl_str_getData("industrialmeters", "METERTYPE");
					String str_FEEDER = p_obj_UserData.pbl_str_getData("industrialmeters", "FEEDER");
					str_distTransformer = p_obj_UserData.pbl_str_getData("industrialmeters", "DISTTRANSFORMER");
					String str_METERNO = p_obj_UserData.pbl_str_getData("industrialmeters", "METERNO");
					String str_LOCATION = p_obj_UserData.pbl_str_getData("industrialmeters", "LOCATION");
					String str_MANUFACTURER = p_obj_UserData.pbl_str_getData("industrialmeters", "MANUFACTURER");
					String str_METERCODE_CMB = p_obj_UserData.pbl_str_getData("industrialmeters", "METERCODE");
					String str_MULTIPLYFACTOR = p_obj_UserData.pbl_str_getData("industrialmeters", "MULTIPLYFACTOR");
					String str_METERRANGE = p_obj_UserData.pbl_str_getData("industrialmeters", "METERRANGE");
					String str_INITIALMR = p_obj_UserData.pbl_str_getData("industrialmeters", "INITIALMR");
					String str_METERCODE = "";
					String l_str_METERCODE = "";
					String METERCODE = "";
					feeder = str_FEEDER;
					String Query = "select MT_METERCODE from AVU_METERCODE_LIST where MT_VIEW_ID=" + str_METERCODE_CMB;
					ResultSet rst_RS = pbl_stc_rst_executeQuery(Query);

					try {
						if (rst_RS.next()) {
							METERCODE = rst_RS.getString("MT_METERCODE");
						} else {
						}
					} catch (Exception p_obj_ex) {
						p_obj_ex.printStackTrace();
					}

					if (METERCODE != null && str_MeterType.equals("3")) {
						String str_MeterQuery = "select METERCODE from mu_industrialmeters where CU_NAMECONTACTS_DETAIL_ID='" + int_ParentLink_ID + "' and SETNO='1' and METERTYPE='1'";
						rst_RS = pbl_stc_rst_executeQuery(str_MeterQuery);

						try {
							if (rst_RS.next()) {
								METERCODE = rst_RS.getString("METERCODE");
								str_METERRANGE = rst_RS.getString("METERRANGE");
								String query_mc = "SELECT mt_id FROM tbl_md_metertypes inner join tbl_md_metertypedetails on MTD_MT_ID_REF = MT_ID WHERE MT_METERCODE = '" + METERCODE + "'" + " AND MT_MANUF_ID_REF = '" + str_MANUFACTURER + "'" + " AND MT_METERRANGE = '" + str_METERRANGE + "'" + " AND MTD_MULTIPLYINGFACTORVALUE = '" + str_MULTIPLYFACTOR + "'";
								rst_RS = pbl_stc_rst_executeQuery(query_mc);
								if (rst_RS.next()) {
									str_METERCODE = rst_RS.getString("MT_ID");
								}
							} else {
							}
						} catch (Exception p_obj_ex) {
							p_obj_ex.printStackTrace();
						}
					} else {
						String query_mc = "SELECT mt_id FROM tbl_md_metertypes inner join tbl_md_metertypedetails on MTD_MT_ID_REF = MT_ID WHERE MT_METERCODE = '" + METERCODE + "'" + " AND MT_MANUF_ID_REF = '" + str_MANUFACTURER + "'" + " AND MT_METERRANGE = '" + str_METERRANGE + "'" + " AND MTD_MULTIPLYINGFACTORVALUE = '" + str_MULTIPLYFACTOR + "'";
						rst_RS = pbl_stc_rst_executeQuery(query_mc);

						try {
							if (rst_RS.next()) {
								str_METERCODE = rst_RS.getString("MT_ID");
							} else {
							}
						} catch (Exception p_obj_ex) {
							p_obj_ex.printStackTrace();
						}
					}

					boolean bln_IsFirstError_KWH = true;
					String str_Header_KWHMeterError = "\nError List for KWH Meter of Set No " + str_SetNo;
					if (str_MeterType != null && !str_MeterType.trim().equals("")) {
						if (!str_MeterType.equals("1") && !str_MeterType.equals("2") && !str_MeterType.equals("3")) {
							if (bln_IsFirstError_KWH) {
								str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
								bln_IsFirstError_KWH = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2104);
							al_ErrorList.add(2104);
						}
					} else {
						if (bln_IsFirstError_KWH) {
							str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
							bln_IsFirstError_KWH = false;
						}

						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2103);
						al_ErrorList.add(2103);
					}

					if (str_FEEDER != null && !str_FEEDER.trim().equals("")) {
						int int_FeederCode = Integer.parseInt(str_FEEDER);
						cls_Feeder obj_Feeder = new cls_Feeder(int_FeederCode, int_OUID);
						int int_result = obj_Feeder.pbl_int_CheckFeederExistence();
						if (int_result != 0) {
							if (bln_IsFirstError_KWH) {
								str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
								bln_IsFirstError_KWH = false;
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

						if (int_F_OU_ID_REF != int_OUID && !al_ErrorList.contains(2326)) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2326);
							al_ErrorList.add(2326);
						}

						if (str_distTransformer != null && !str_distTransformer.trim().equals("")) {
							int int_distTransformer = Integer.parseInt(str_distTransformer);
							cls_Transformer obj_Transformer = new cls_Transformer(int_distTransformer);
							int_result = obj_Feeder.pbl_int_CheckFeederExistence();
							if (int_result != 0) {
								if (bln_IsFirstError_KWH) {
									str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
									bln_IsFirstError_KWH = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
								al_ErrorList.add(int_result);
							}

							if (obj_Transformer.pbl_int_getFeeder() != int_FeederCode) {
								if (bln_IsFirstError_KWH) {
									str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
									bln_IsFirstError_KWH = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2163);
								al_ErrorList.add(2163);
							}
						} else {
							if (bln_IsFirstError_KWH) {
								str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
								bln_IsFirstError_KWH = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2162);
							al_ErrorList.add(2162);
						}
					} else {
						if (bln_IsFirstError_KWH) {
							str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
							bln_IsFirstError_KWH = false;
						}

						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2102);
						al_ErrorList.add(2102);
					}

					if (str_METERNO == null || str_METERNO.trim().equals("")) {
						if (bln_IsFirstError_KWH) {
							str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
							bln_IsFirstError_KWH = false;
						}

						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2070);
						al_ErrorList.add(2070);
					}

					if (!str_ISNETMETERING.equals("Y")) {
						int result = 0;
						String str_return = p_obj_UserData.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call Fnc_check_meter_InErp(1,'" + str_METERNO + "' , 0 ,'" + str_ERP_TRACKING_NO + "' , " + this.m_int_recID + " ) }");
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

					p_obj_UserData.prt_vid_setQuery(" SELECT COUNT(*)  FROM tbl_md_customermeterdetails WHERE  CMD_MANUF_ID_REF = " + str_MANUFACTURER + " and  cmd_meterstatus >=0 AND cmd_meternumber = '" + str_METERNO + "' ");
					int int_count = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
					if (int_count > 0) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2587);
						al_ErrorList.add(2587);
					}

					if (str_LOCATION != null && !str_LOCATION.trim().equals("")) {
						int int_LocCode = Integer.parseInt(str_LOCATION);
						cls_Location obj_Loc = new cls_Location(int_LocCode);
						int int_result = obj_Loc.pbl_int_CheckLocationExistence();
						if (int_result != 0) {
							if (bln_IsFirstError_KWH) {
								str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
								bln_IsFirstError_KWH = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
							al_ErrorList.add(int_result);
						}
					} else {
						if (bln_IsFirstError_KWH) {
							str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
							bln_IsFirstError_KWH = false;
						}

						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2072);
						al_ErrorList.add(2072);
					}

					int int_ManufCode = -1;
					if (str_MANUFACTURER != null && !str_MANUFACTURER.trim().equals("")) {
						int_ManufCode = Integer.parseInt(str_MANUFACTURER);
						cls_Manufacturer obj_Manuf = new cls_Manufacturer(int_ManufCode);
						int int_result = obj_Manuf.pbl_int_CheckManufacturerExistence();
						if (int_result != 0) {
							if (bln_IsFirstError_KWH) {
								str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
								bln_IsFirstError_KWH = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
							al_ErrorList.add(int_result);
						}
					} else {
						if (bln_IsFirstError_KWH) {
							str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
							bln_IsFirstError_KWH = false;
						}

						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2074);
						al_ErrorList.add(2074);
					}

					int int_MF = -1;
					if (str_MULTIPLYFACTOR != null && !str_MULTIPLYFACTOR.trim().equals("")) {
						int_MF = Integer.parseInt(str_MULTIPLYFACTOR);
					} else {
						if (bln_IsFirstError_KWH) {
							str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
							bln_IsFirstError_KWH = false;
						}

						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2079);
						al_ErrorList.add(2079);
					}

					if (str_METERCODE != null && !str_METERCODE.trim().equals("")) {
						int int_MeterTypeID = Integer.parseInt(str_METERCODE);
						cls_MeterType obj_MT = new cls_MeterType(int_MeterTypeID);
						int int_result = obj_MT.pbl_int_CheckMeterTypeExistence();
						if (int_result != 0) {
							if (bln_IsFirstError_KWH) {
								str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
								bln_IsFirstError_KWH = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
							al_ErrorList.add(int_result);
						} else if (-1 != int_ManufCode) {
							int_result = obj_MT.pbl_int_MatchMeterCodeWithManuf(int_ManufCode);
							if (int_result != 0) {
								if (bln_IsFirstError_KWH) {
									str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
									bln_IsFirstError_KWH = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
								al_ErrorList.add(int_result);
							}

							if (-1 != int_MF) {
								int_result = obj_MT.pbl_int_MatchMeterCodeWithMF((double)int_MF);
								if (int_result != 0) {
									if (bln_IsFirstError_KWH) {
										str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
										bln_IsFirstError_KWH = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
									al_ErrorList.add(int_result);
								}
							}
						}
					} else {
						if (bln_IsFirstError_KWH) {
							str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
							bln_IsFirstError_KWH = false;
						}

						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2078);
						al_ErrorList.add(2078);
					}

					int int_MRange = -1;
					if (str_METERRANGE != null && !str_METERRANGE.trim().equals("")) {
						int_MRange = Integer.parseInt(str_METERRANGE);
					} else {
						if (bln_IsFirstError_KWH) {
							str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
							bln_IsFirstError_KWH = false;
						}

						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2101);
						al_ErrorList.add(2101);
					}

					if (str_INITIALMR != null && !str_INITIALMR.trim().equals("")) {
						double dbl_MR = Double.parseDouble(str_INITIALMR);
						if (-1 != int_MRange) {
							double dbl_No = Math.pow((double)10.0F, new Double((double)int_MRange));
							if (dbl_MR >= dbl_No) {
								if (bln_IsFirstError_KWH) {
									str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
									bln_IsFirstError_KWH = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2083);
								al_ErrorList.add(2083);
							}
						}
					} else {
						if (bln_IsFirstError_KWH) {
							str_ErrorList = str_ErrorList + str_Header_KWHMeterError;
							bln_IsFirstError_KWH = false;
						}

						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2082);
						al_ErrorList.add(2082);
					}

					int int_IsCombo = 0;
					if (str_IsCombo != null && str_IsCombo.equals("Y")) {
						int_IsCombo = 1;
					}

					String str_Meter_Query = "insert into tbl_meterdetails (UCMD_DOC_ID_REF,UCMD_CUST_ID_REF,UCMD_CMD_ID_REF,UCMD_SETNO,UCMD_METERCATEGORY,UCMD_ISCOMBO,UCMD_F_ID_REF,UCMD_DT_ID_REF,UCMD_METERNUMBER,UCMD_ML_ID_REF,UCMD_MANUF_ID_REF,UCMD_MT_ID_REF,UCMD_MULTIPLYINGFACTOR,UCMD_METERRANGE,UCMD_PRESENTREADING,UCMD_KVARHCODE,UCMD_RESETNO,UCMD_METERSTATUS,UCMD_VERSION) values(" + int_NextDocID + "," + "0," + "0," + str_SetNo + "," + str_MeterType + "," + int_IsCombo + "," + str_FEEDER + "," + str_distTransformer + "," + this.pvt_MakeQueryValue(str_METERNO) + "," + str_LOCATION + "," + str_MANUFACTURER + "," + str_METERCODE + "," + str_MULTIPLYFACTOR + "," + this.pvt_NullToZero(str_METERRANGE) + "," + this.pvt_NullToZero(str_INITIALMR) + "," + "0," + "0," + "0," + int_Version + ")";
					this.m_obj_Meters_Queries.add(str_Meter_Query);

					for(int i = 2; i <= 3; ++i) {
						if (p_obj_UserData.pbl_bln_isNextRowAvailable("industrialmeters")) {
							String l_str_SetNo = p_obj_UserData.pbl_str_getData("industrialmeters", "SETNO");
							String l_str_IsCombo = str_IsCombo;
							String l_str_MeterType = p_obj_UserData.pbl_str_getData("industrialmeters", "METERTYPE");
							String l_str_KVARH_CODE = p_obj_UserData.pbl_str_getData("industrialmeters", "KVARH_CODE");
							String l_str_RESETNO = p_obj_UserData.pbl_str_getData("industrialmeters", "RESETNO");
							String l_str_METERNO = p_obj_UserData.pbl_str_getData("industrialmeters", "METERNO");
							String l_str_LOCATION = p_obj_UserData.pbl_str_getData("industrialmeters", "LOCATION");
							String l_str_MANUFACTURER = p_obj_UserData.pbl_str_getData("industrialmeters", "MANUFACTURER");
							String l_str_METERCODE_CMB = p_obj_UserData.pbl_str_getData("industrialmeters", "METERCODE");
							String l_str_MULTIPLYFACTOR = p_obj_UserData.pbl_str_getData("industrialmeters", "MULTIPLYFACTOR");
							String l_str_METERRANGE = p_obj_UserData.pbl_str_getData("industrialmeters", "METERRANGE");
							String l_str_INITIALMR = p_obj_UserData.pbl_str_getData("industrialmeters", "INITIALMR");
							Query = "select MT_METERCODE from AVU_METERCODE_LIST where MT_VIEW_ID=" + l_str_METERCODE_CMB;
							rst_RS = pbl_stc_rst_executeQuery(Query);

							try {
								if (rst_RS.next()) {
									METERCODE = rst_RS.getString("MT_METERCODE");
								} else {
								}
							} catch (Exception p_obj_ex) {
								p_obj_ex.printStackTrace();
							}

							if (METERCODE != null && l_str_MeterType.equals("3")) {
								String str_MeterQuery = "select METERCODE,METERRANGE from mu_industrialmeters where CU_NAMECONTACTS_DETAIL_ID='" + int_ParentLink_ID + "' and SETNO='1' and METERTYPE='1'";
								rst_RS = pbl_stc_rst_executeQuery(str_MeterQuery);

								try {
									if (rst_RS.next()) {
										METERCODE = rst_RS.getString("METERCODE");
										l_str_METERRANGE = rst_RS.getString("METERRANGE");
										String query_mc = "SELECT mt_id FROM tbl_md_metertypes inner join tbl_md_metertypedetails on MTD_MT_ID_REF = MT_ID WHERE MT_METERCODE = '" + METERCODE + "'" + " AND MT_MANUF_ID_REF = '" + str_MANUFACTURER + "'" + " AND MT_METERRANGE = '" + str_METERRANGE + "'" + " AND MTD_MULTIPLYINGFACTORVALUE = '" + str_MULTIPLYFACTOR + "'";
										rst_RS = pbl_stc_rst_executeQuery(query_mc);
										if (rst_RS.next()) {
											l_str_METERCODE = rst_RS.getString("MT_ID");
										}
									} else {
									}
								} catch (Exception p_obj_ex) {
									p_obj_ex.printStackTrace();
								}
							} else {
								String query_mc = "SELECT mt_id FROM tbl_md_metertypes inner join tbl_md_metertypedetails on MTD_MT_ID_REF = MT_ID WHERE MT_METERCODE = '" + METERCODE + "'" + " AND MT_MANUF_ID_REF = '" + l_str_MANUFACTURER + "'" + " AND MT_METERRANGE = '" + l_str_METERRANGE + "'" + " AND MTD_MULTIPLYINGFACTORVALUE = '" + l_str_MULTIPLYFACTOR + "'";
								rst_RS = pbl_stc_rst_executeQuery(query_mc);

								try {
									if (rst_RS.next()) {
										l_str_METERCODE = rst_RS.getString("MT_ID");
									} else {
									}
								} catch (Exception p_obj_ex) {
									p_obj_ex.printStackTrace();
								}
							}

							String str_M_Type = "";
							if (l_str_MeterType.equals("2")) {
								str_M_Type = "KVARH";
							} else if (l_str_MeterType.equals("3")) {
								str_M_Type = "MDI";
							}

							boolean bln_IsFirstError_KM = true;
							String str_Header_KM_MeterError = "\nError List for " + str_M_Type + " Meter of Set No " + l_str_SetNo;
							int l_int_MeterType = 0;
							if (l_str_MeterType != null && !l_str_MeterType.trim().equals("")) {
								if (!str_MeterType.equals("1") && !str_MeterType.equals("2") && !str_MeterType.equals("3")) {
									if (bln_IsFirstError_KM) {
										str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
										bln_IsFirstError_KM = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2104);
									al_ErrorList.add(2104);
								} else {
									l_int_MeterType = Integer.parseInt(l_str_MeterType);
								}
							} else {
								if (bln_IsFirstError_KM) {
									str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
									bln_IsFirstError_KM = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2103);
								al_ErrorList.add(2103);
							}

							if (2 == l_int_MeterType) {
								if (l_str_KVARH_CODE != null && !l_str_KVARH_CODE.trim().equals("")) {
									if (!l_str_KVARH_CODE.equals("1") && !l_str_KVARH_CODE.equals("2")) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2106);
										al_ErrorList.add(2106);
									}
								} else {
									if (bln_IsFirstError_KM) {
										str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
										bln_IsFirstError_KM = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2105);
									al_ErrorList.add(2105);
								}
							}

							int int_ResetNumber = 0;
							if (3 == l_int_MeterType) {
								if (l_str_RESETNO != null && !l_str_RESETNO.trim().equals("")) {
									int_ResetNumber = Integer.parseInt(l_str_RESETNO);
									if (int_ResetNumber > 999) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2113);
										al_ErrorList.add(2113);
									}
								} else {
									if (bln_IsFirstError_KM) {
										str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
										bln_IsFirstError_KM = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2140);
									al_ErrorList.add(2140);
								}
							}

							try {
								if (l_str_METERNO != null && !l_str_METERNO.trim().equals("")) {
									if (l_str_IsCombo != null && l_str_IsCombo.equals("Y") && str_METERNO != null && !str_METERNO.trim().equals("") && !str_METERNO.trim().equalsIgnoreCase(l_str_METERNO)) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2107);
										al_ErrorList.add(2107);
									}
								} else {
									if (bln_IsFirstError_KM) {
										str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
										bln_IsFirstError_KM = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2070);
									al_ErrorList.add(2070);
								}
							} catch (Exception p_obj_Exp) {
								p_obj_Exp.printStackTrace();
							}

							if (l_str_LOCATION != null && !l_str_LOCATION.trim().equals("")) {
								if (str_IsCombo != null && str_IsCombo.equals("Y")) {
									if (str_LOCATION != null && !str_LOCATION.trim().equals("") && !str_LOCATION.equals(l_str_LOCATION)) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2108);
										al_ErrorList.add(2108);
									}
								} else {
									int int_LocCode = Integer.parseInt(str_LOCATION);
									cls_Location obj_Loc = new cls_Location(int_LocCode);
									int int_result = obj_Loc.pbl_int_CheckLocationExistence();
									if (int_result != 0) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
										al_ErrorList.add(int_result);
									}
								}
							} else {
								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2072);
								al_ErrorList.add(2072);
							}

							int int_ManufCode_KM = -1;
							if (l_str_MANUFACTURER != null && !l_str_MANUFACTURER.trim().equals("")) {
								if (str_IsCombo != null && str_IsCombo.equals("Y")) {
									if (str_MANUFACTURER != null && !str_MANUFACTURER.trim().equals("") && !str_MANUFACTURER.equals(l_str_MANUFACTURER)) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2109);
										al_ErrorList.add(2109);
									}
								} else {
									int_ManufCode_KM = Integer.parseInt(l_str_MANUFACTURER);
									cls_Manufacturer obj_Manuf = new cls_Manufacturer(int_ManufCode_KM);
									int int_result = obj_Manuf.pbl_int_CheckManufacturerExistence();
									if (int_result != 0) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
										al_ErrorList.add(int_result);
									}
								}
							} else {
								if (bln_IsFirstError_KM) {
									str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
									bln_IsFirstError_KM = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2074);
								al_ErrorList.add(2074);
							}

							int int_mf = -1;
							if (l_str_MULTIPLYFACTOR != null && !l_str_MULTIPLYFACTOR.trim().equals("")) {
								if (str_IsCombo != null && str_IsCombo.equals("Y")) {
									if (str_MULTIPLYFACTOR != null && !str_MULTIPLYFACTOR.trim().equals("") && !str_MULTIPLYFACTOR.equals(l_str_MULTIPLYFACTOR)) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2111);
										al_ErrorList.add(2111);
									}
								} else {
									int_mf = Integer.parseInt(l_str_MULTIPLYFACTOR);
								}
							} else {
								if (bln_IsFirstError_KM) {
									str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
									bln_IsFirstError_KM = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2079);
								al_ErrorList.add(2079);
							}

							if (l_str_METERCODE != null && !l_str_METERCODE.trim().equals("")) {
								if (str_IsCombo != null && str_IsCombo.equals("Y")) {
									if (str_METERCODE != null && !str_METERCODE.trim().equals("") && !str_METERCODE.equals(l_str_METERCODE)) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2110);
										al_ErrorList.add(2110);
									}
								} else {
									int int_MeterTypeID = Integer.parseInt(l_str_METERCODE);
									cls_MeterType obj_MT = new cls_MeterType(int_MeterTypeID);
									int int_result = obj_MT.pbl_int_CheckMeterTypeExistence();
									if (int_result != 0) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
										al_ErrorList.add(int_result);
									} else if (-1 != int_ManufCode_KM) {
										int_result = obj_MT.pbl_int_MatchMeterCodeWithManuf(int_ManufCode_KM);
										if (int_result != 0) {
											if (bln_IsFirstError_KM) {
												str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
												bln_IsFirstError_KM = false;
											}

											str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
											al_ErrorList.add(int_result);
										}

										if (-1 != int_mf) {
											int_result = obj_MT.pbl_int_MatchMeterCodeWithMF((double)int_mf);
											if (int_result != 0) {
												if (bln_IsFirstError_KM) {
													str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
													bln_IsFirstError_KM = false;
												}

												str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
												al_ErrorList.add(int_result);
											}
										}
									}
								}
							} else {
								if (bln_IsFirstError_KM) {
									str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
									bln_IsFirstError_KM = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2078);
								al_ErrorList.add(2078);
							}

							int int_MRange_KM = -1;
							if (2 == l_int_MeterType) {
								if (l_str_METERRANGE != null && !l_str_METERRANGE.trim().equals("")) {
									if (str_IsCombo != null && str_IsCombo.equals("Y")) {
										if (str_METERRANGE != null && !str_METERRANGE.trim().equals("") && 2 == l_int_MeterType) {
											if (!str_METERRANGE.equals(l_str_METERRANGE)) {
												if (bln_IsFirstError_KM) {
													str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
													bln_IsFirstError_KM = false;
												}

												str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2112);
												al_ErrorList.add(2112);
											} else {
												int_MRange_KM = Integer.parseInt(l_str_METERRANGE);
											}
										}
									} else {
										int_MRange_KM = Integer.parseInt(l_str_METERRANGE);
									}
								} else {
									if (bln_IsFirstError_KM) {
										str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
										bln_IsFirstError_KM = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2101);
									al_ErrorList.add(2101);
								}
							}

							if (l_str_INITIALMR != null && !l_str_INITIALMR.trim().equals("")) {
								double int_MR = Double.parseDouble(l_str_INITIALMR);
								if (-1 != int_MRange_KM && 3 != l_int_MeterType) {
									double dbl_No = Math.pow((double)10.0F, new Double((double)int_MRange_KM));
									if (int_MR >= dbl_No) {
										if (bln_IsFirstError_KM) {
											str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
											bln_IsFirstError_KM = false;
										}

										str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2083);
										al_ErrorList.add(2083);
									}
								}
							} else {
								if (bln_IsFirstError_KM) {
									str_ErrorList = str_ErrorList + str_Header_KM_MeterError;
									bln_IsFirstError_KM = false;
								}

								str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2082);
								al_ErrorList.add(2082);
							}

							String str_Meter_Query_KM = "insert into tbl_meterdetails (UCMD_DOC_ID_REF,UCMD_CUST_ID_REF,UCMD_CMD_ID_REF,UCMD_SETNO,UCMD_METERCATEGORY,UCMD_ISCOMBO,UCMD_F_ID_REF,UCMD_DT_ID_REF,UCMD_KVARHCODE,UCMD_RESETNO,UCMD_METERNUMBER,UCMD_ML_ID_REF,UCMD_MANUF_ID_REF,UCMD_MT_ID_REF,UCMD_MULTIPLYINGFACTOR,UCMD_METERRANGE,UCMD_PRESENTREADING,UCMD_METERSTATUS,UCMD_VERSION) values(" + int_NextDocID + "," + "0," + "0," + l_str_SetNo + "," + l_str_MeterType + "," + int_IsCombo + "," + str_FEEDER + "," + str_distTransformer + "," + this.pvt_NullToZero(l_str_KVARH_CODE) + "," + int_ResetNumber + "," + this.pvt_MakeQueryValue(l_str_METERNO) + "," + l_str_LOCATION + "," + l_str_MANUFACTURER + "," + l_str_METERCODE + "," + l_str_MULTIPLYFACTOR + "," + this.pvt_NullToZero(l_str_METERRANGE) + "," + this.pvt_NullToZero(l_str_INITIALMR) + "," + "0," + int_Version + ")";
							this.m_obj_Meters_Queries.add(str_Meter_Query_KM);
						} else {
						}
					}

					++int_IndSetCounter;
				}

			}

			if (int_IndSetCounter != int_NoOfMeters) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2089);
				al_ErrorList.add(2089);
			}
		}

		result2 = 0;
		str_return2 = p_obj_UserData.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_GEN_CHECKS(1, " + this.m_int_recID + " , " + int_TrfID + "     ) }");
		if (isNumericString(str_return2)) {
			result2 = Integer.parseInt(str_return2);
			if (result2 != 1) {
				str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(result2);
				al_ErrorList.add(result2);
			}
		}
	}
}
