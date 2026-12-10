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
 * decompiled lines 4205-4411 of the deployed Compiere.jar class (2026-09-11; E:\lesco source is older, see {@link ActivationSubmit}).
 * <p>
 * Tabs "Street Light Category" (act_streetlightcategory) and "Street Light Fixtures" (streetlightfixtures), only for tariff code 72 /
 * 73: category, line length, wattage and bulbs, tbl_streetlightdetail inserts.
 * <p>
 * Same checks, order, SQL text and error codes as Compiere. The top-level locals of the Compiere method that later parts read are
 * fields here (the method is split over the ActivationValidate* classes, one class per part of the window, each extending the
 * previous one). Unused-looking assignments, empty branches and catch blocks are kept as in Compiere.
 */
@SuppressWarnings({ "unused", "deprecation", "removal" })
public abstract class ActivationValidateStreetLight extends ActivationValidateIndMeters {

	protected int int_SLC_ID;
	protected double dbl_LineLength;
	protected double dbl_Rate;
	protected int int_SLD_counter;
	protected int int_GrandTotalWattage;

	/** Compiere pbl_bln_ValidateActivation, decompiled lines 4205-4411 */
	protected void pvt_vid_ValidateStreetLight(pbl_cls_ConnectionActivationDocument p_obj_UserData, int int_ParentLink_ID) throws Exception {
		int_SLC_ID = -1;
		dbl_LineLength = (double)-1.0F;
		dbl_Rate = (double)-1.0F;
		if (int_TrfCode == 72 || int_TrfCode == 73) {
			if (!p_obj_UserData.pbl_bln_isNextRowAvailable("act_streetlightcategory")) {
				str_ErrorList = str_ErrorList + "\nStreet Light Info Data Not Found";
				al_ErrorList.add(0);
			} else {
				String str_SLC = p_obj_UserData.pbl_str_getData("act_streetlightcategory", "STREETLIGHTCATEGORY");
				String str_Length = p_obj_UserData.pbl_str_getData("act_streetlightcategory", "LINELENGTH");
				if (str_SLC != null && !str_SLC.trim().equals("")) {
					try {
						int_SLC_ID = Integer.parseInt(str_SLC);
					} catch (Exception p_obj_Exp) {
						p_obj_Exp.printStackTrace();
					}

					cls_StreetLightCategory obj_SLC = new cls_StreetLightCategory(int_SLC_ID);
					int int_result = obj_SLC.pbl_int_CheckSLCExistence();
					if (int_result != 0) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
						al_ErrorList.add(int_result);
					} else {
						dbl_Rate = obj_SLC.pbl_dbl_getRate();
					}

					if (str_Length != null && str_Length.trim().equals("")) {
						str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2099);
						al_ErrorList.add(2099);
					} else {
						try {
							dbl_LineLength = Double.parseDouble(str_Length);
						} catch (Exception p_obj_Exp) {
							p_obj_Exp.printStackTrace();
						}

						if (dbl_LineLength <= (double)0.0F) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2098);
							al_ErrorList.add(2098);
						}

						if (dbl_LineLength > (double)999.0F) {
							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2100);
							al_ErrorList.add(2100);
						}
					}
				} else {
					str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2087);
					al_ErrorList.add(2087);
				}
			}
		}

		int_SLD_counter = 0;
		int_GrandTotalWattage = 0;
		if (int_TrfCode == 72 || int_TrfCode == 73) {
			String str_SelectSLQuery = "SELECT * FROM streetlightfixtures WHERE newactivation_id=" + this.m_int_recID + " order by STREETLIGHTFIXTURES_ID";
			p_obj_UserData.pbl_bln_addNewTable("streetlightfixtures", str_SelectSLQuery);

			while(p_obj_UserData.pbl_bln_isNextRowAvailable("streetlightfixtures") && int_SLD_counter < 15) {
				boolean bln_IsFirstError_SLD = true;
				StringBuilder var10000 = new StringBuilder("\nError List for Street Light Fixtures Record No ");
				++int_SLD_counter;
				String str_Header_SLDError = var10000.append(int_SLD_counter).toString();
				String str_W = p_obj_UserData.pbl_str_getData("streetlightfixtures", "WATTAGE");
				String str_TW = p_obj_UserData.pbl_str_getData("streetlightfixtures", "TOTALWATTAGE");
				if (str_W != null && !str_W.trim().equals("")) {
					int int_WID = -1;

					try {
						int_WID = Integer.parseInt(str_W);
					} catch (Exception p_obj_Exp) {
						p_obj_Exp.printStackTrace();
					}

					if (int_WID != 0) {
						cls_Wattage obj_W = new cls_Wattage(int_WID);
						int int_result = obj_W.pbl_int_CheckWattageExistence();
						if (int_result != 0) {
							if (bln_IsFirstError_SLD) {
								str_ErrorList = str_ErrorList + str_Header_SLDError;
								bln_IsFirstError_SLD = false;
							}

							str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(int_result);
							al_ErrorList.add(int_result);
						} else if (str_TW != null && !str_TW.trim().equals("")) {
							int int_TW = 0;

							try {
								int_TW = Integer.parseInt(str_TW);
							} catch (Exception p_obj_Exp) {
								p_obj_Exp.printStackTrace();
							}

							if (int_TW > 0) {
								String str_WB = p_obj_UserData.pbl_str_getData("streetlightfixtures", "WAPDABULB");
								String str_LBB = p_obj_UserData.pbl_str_getData("streetlightfixtures", "LOCALBODYBULB");
								String str_LBT = p_obj_UserData.pbl_str_getData("streetlightfixtures", "LOCALBODYTUBE");
								String str_LBL = p_obj_UserData.pbl_str_getData("streetlightfixtures", "LOCALBODYLAMP");
								int int_WB = 0;
								int int_LBB = 0;
								int int_LBT = 0;
								int int_LBL = 0;

								try {
									if (str_WB != null && !str_WB.trim().equals("")) {
										int_WB = Integer.parseInt(str_WB);
									}

									if (str_LBB != null && !str_LBB.trim().equals("")) {
										int_LBB = Integer.parseInt(str_LBB);
									}

									if (str_LBT != null && !str_LBT.trim().equals("")) {
										int_LBT = Integer.parseInt(str_LBT);
									}

									if (str_LBL != null && !str_LBL.trim().equals("")) {
										int_LBL = Integer.parseInt(str_LBL);
									}
								} catch (Exception p_obj_E) {
									p_obj_E.printStackTrace();
								}

								int int_Wattage = obj_W.pbl_int_GetWattage();
								int int_CanWB = obj_W.pbl_int_GetIsWapdaBulb();
								int int_CanLB = obj_W.pbl_int_GetIsLocalBulb();
								int int_CanLT = obj_W.pbl_int_GetIsLocalTube();
								int int_CanLL = obj_W.pbl_int_GetIsLocalLamp();
								if (int_CanWB == 0 && int_WB > 0) {
									if (bln_IsFirstError_SLD) {
										str_ErrorList = str_ErrorList + str_Header_SLDError;
										bln_IsFirstError_SLD = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2094);
									al_ErrorList.add(2094);
								}

								if (int_CanLB == 0 && int_LBB > 0) {
									if (bln_IsFirstError_SLD) {
										str_ErrorList = str_ErrorList + str_Header_SLDError;
										bln_IsFirstError_SLD = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2095);
									al_ErrorList.add(2095);
								}

								if (int_CanLT == 0 && int_LBT > 0) {
									if (bln_IsFirstError_SLD) {
										str_ErrorList = str_ErrorList + str_Header_SLDError;
										bln_IsFirstError_SLD = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2096);
									al_ErrorList.add(2096);
								}

								if (int_CanLL == 0 && int_LBL > 0) {
									if (bln_IsFirstError_SLD) {
										str_ErrorList = str_ErrorList + str_Header_SLDError;
										bln_IsFirstError_SLD = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2097);
									al_ErrorList.add(2097);
								}

								int int_tot_wattage = (int_Wattage * int_WB + int_Wattage * int_LBB + int_Wattage * int_LBT + int_Wattage * int_LBL) / 1000;
								if (int_tot_wattage != int_TW) {
									if (bln_IsFirstError_SLD) {
										str_ErrorList = str_ErrorList + str_Header_SLDError;
										bln_IsFirstError_SLD = false;
									}

									str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2114);
									al_ErrorList.add(2114);
								}

								String str_SLD_Query = "Insert into tbl_streetlightdetail (UCSLD_ID,UCSLD_DOC_ID_REF,UCSLD_CUST_ID_REF,UCSLD_WC_ID_REF,UCSLD_WAPDABULB,UCSLD_LOCALBODYBULB,UCSLD_LOCALBODYTUBE,UCSLD_LOCALBODYLAMP,UCSLD_TOTALWATTAGE,UCSLD_REMARKS,UCSLD_VERSION) values(0," + int_NextDocID + "," + "0," + int_WID + "," + str_WB + "," + str_LBB + "," + str_LBT + "," + str_LBL + "," + int_TW + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("streetlightfixtures", "REMARKS")) + "," + int_Version + ")";
								this.m_obj_StreetLightDetail_Queries.add(str_SLD_Query);
								int_GrandTotalWattage += int_TW;
							}
						} else {
						}
					}
				} else {
				}
			}
		}
	}
}
