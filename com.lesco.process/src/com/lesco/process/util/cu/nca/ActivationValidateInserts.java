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
 * decompiled lines 4412-4471 of the deployed Compiere.jar class (2026-09-11; E:\lesco source is older, see {@link ActivationSubmit}).
 * <p>
 * The document queries built at the end of the validation: TBL_DOC_INDEX update (type 3, Submitted 18, action 11), TBL_DOC_ENTITIES,
 * TBL_DOC_HISTORY, tbl_customer, tbl_personalinfo, tbl_connectioninfo, tbl_miscinfo, tbl_customertypedetail (cus_attributes),
 * tbl_streetlightinfo.
 * <p>
 * Same checks, order, SQL text and error codes as Compiere. The top-level locals of the Compiere method that later parts read are
 * fields here (the method is split over the ActivationValidate* classes, one class per part of the window, each extending the
 * previous one). Unused-looking assignments, empty branches and catch blocks are kept as in Compiere.
 */
@SuppressWarnings({ "unused", "deprecation", "removal" })
public abstract class ActivationValidateInserts extends ActivationValidateStreetLight {

	protected int int_DocType_ID;
	protected int int_DocStatus_ID;
	protected int int_Action_ID;
	protected int int_IsCorporate;
	protected String str_CorporateID;
	protected int int_IsGSTExempted;
	protected String str_IsGSTExempted;
	protected int int_feeder;
	protected int connectionType_New;
	protected double load_New;
	protected int int_IsStreetLight;
	protected int int_IsEITExempted;
	protected String str_value;

	/** Compiere pbl_bln_ValidateActivation, decompiled lines 4412-4471 */
	protected void pvt_vid_BuildDocumentQueries(pbl_cls_ConnectionActivationDocument p_obj_UserData, int int_ParentLink_ID) throws Exception {
		int_DocType_ID = 3;
		int_DocStatus_ID = 18;
		int_Action_ID = 11;
		this.m_str_Doc_Query = "Update TBL_DOC_INDEX Set DOC_DOCT_ID_REF=" + int_DocType_ID + "," + "DOC_DOCS_ID_REF=" + int_DocStatus_ID + "," + "DOC_LASTACTION_TIMESTAMP = sysdate , " + "DOC_OU_ID_REF=" + int_OUID + "," + "DOC_EXECUTIONDATE = to_date('" + str_ConnDate + "','YYYY-MM-DD')," + "DOC_CURRENTVERSION=" + int_Version + "," + "DOC_BILLCYC_ID_REF=(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 )," + "DOC_ISPOSTED=0" + " WHERE DOC_ID=" + int_NextDocID;
		this.m_str_Entities_Query = "Insert into TBL_DOC_ENTITIES (DOCE_DOC_ID_REF,DOCE_CUST_ID_REF,DOCE_DEF_ID_REF,DOCE_B_ID_REF,DOCE_OU_ID_REF,DOCE_F_ID_REF,DOCE_CONSUMERNO) VALUES (" + int_NextDocID + "," + "0," + "0," + int_BID + "," + int_OUID + "," + "0," + int_CNo + ")";
		this.m_str_History_Query = "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + int_NextDocID + "," + "sysdate," + this.m_User_ID + "," + int_OUID + "," + int_Version + "," + "'New Connection Activation Submitted'," + int_DocStatus_ID + "," + int_Action_ID + ")";
		int_IsCorporate = 0;
		str_CorporateID = p_obj_UserData.pbl_str_getData("newactivation", "CORPORATEID");
		if (str_CorporateID != null && !str_CorporateID.trim().equals("") && !str_CorporateID.trim().equals("0")) {
			int_IsCorporate = 1;
		}

		int_IsGSTExempted = 0;
		str_IsGSTExempted = p_obj_UserData.pbl_str_getData("newactivation", "ISGSTEXEMPTED");
		if (str_IsGSTExempted != null && str_IsGSTExempted.equalsIgnoreCase("Y")) {
			int_IsGSTExempted = 1;
		}

		int_feeder = Integer.parseInt(feeder);
		connectionType_New = Integer.parseInt(str_ConnectionType);
		load_New = Double.parseDouble(str_Load);
		if (connectionType_New == 2 && load_New > (double)500.0F) {
			connectionType_New = 3;
		}

		this.m_str_Customer_Query = "Insert into tbl_customer (UCUST_ID,UCUST_DOC_ID_REF,UCUST_ISCORPORATE,UCUST_ISGSTEXEMPTED,UCUST_CORPORATE_ID,UCUST_CONNECTIONTYPE_REF,UCUST_CONSUMERNO,UCUST_B_ID_REF,UCUST_OU_ID_REF,UCUST_ISWAPDAEMPLOYEE,UCUST_RURALURBAN,UCUST_STATUS,UCUST_VERSION) values(0," + int_NextDocID + "," + int_IsCorporate + "," + int_IsGSTExempted + "," + str_CorporateID + "," + connectionType_New + "," + int_CNo + "," + int_BID + "," + int_OUID + "," + "0," + str_RU + "," + "0," + int_Version + ")";
		this.m_str_PersonalInfo_Query = "Insert into tbl_personalinfo (UPI_DOC_ID_REF,UPI_CUST_ID_REF,UPI_NAME,UPI_RELATIONTYPE_REF,UPI_RELATIONNAME,UPI_ADDRESS1,UPI_ADDRESS2,UPI_CTY_ID_REF,UPI_AREA_AB_ID_REF,UPI_BLOCK_AB_ID_REF,UPI_PHONE,UPI_FAX,UPI_CELL,UPI_CELL1,UPI_CELL2,UPI_CELL3,UPI_CELL4,UPI_EMAIL,UPI_NIC,UPI_GST,UPI_NTN,UPI_APPLICATIONDATE,UPI_APPLICATIONNO,UPI_VERSION , UPI_ERP_TRACKING_NO) Values(" + int_NextDocID + "," + "0," + this.pvt_MakeQueryValue(str_Name) + "," + p_obj_UserData.pbl_str_getData("act_connectioninfo", "RELATIONTYPE") + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "RELATIONNAME")) + "," + this.pvt_MakeQueryValue(str_Address) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "ADDRESSLINE2")) + "," + p_obj_UserData.pbl_str_getData("act_connectioninfo", "CITY") + "," + p_obj_UserData.pbl_str_getData("act_connectioninfo", "AREA") + "," + p_obj_UserData.pbl_str_getData("act_connectioninfo", "BLOCK") + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "PHONE")) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "FAX")) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL")) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL1")) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL2")) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL3")) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "CELL4")) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "EMAIL")) + "," + this.pvt_MakeQueryValue(str_NIC) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "GSTNO")) + "," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "NTN")) + "," + "to_date('" + str_AppDate + "','YYYY-MM-DD')," + this.pvt_MakeQueryValue(str_AppNo) + "," + int_Version + "," + str_ERP_TRACKING_NO + ")";
		int_IsStreetLight = 0;
		if (72 == int_TrfCode || 73 == int_TrfCode) {
			int_IsStreetLight = 1;
		}

		int_IsEITExempted = 0;
		if (str_ETAXEXEMPT != null && str_ETAXEXEMPT.equalsIgnoreCase("Y")) {
			int_IsEITExempted = 1;
		}

		this.m_str_ConnectionInfo_Query = "insert into tbl_connectioninfo (UCI_DOC_ID_REF,UCI_CUST_ID_REF,UCI_DATEOFCONNECTION,UCI_TRF_ID_REF,UCI_LOAD,UCI_F_ID_REF,UCI_DT_ID_REF,UCI_CABLEOPERATOR,UCI_SUPPLYPOINTS,UCI_SEASONALCODE_REF,UCI_INCOMETAXCODE_REF,UCI_GST_CODE ,UCI_ETAX_CODE ,UCI_FTAX_CODE ,UCI_STAX_CODE ,UCI_ITS_CODE ,UCI_RSTAX_CODE ,UCI_ASTAX_CODE ,UCI_ATAX_CODE ,UCI_ELECTRICITYDUTY,UCI_ISSTREETLIGHT,UCI_IS_ETAX_EXMT,UCI_STRN_NO,UCI_VERSION ) values(" + int_NextDocID + "," + "0," + "to_date('" + str_ConnDate + "','YYYY-MM-DD')," + str_Trf + "," + str_Load + "," + int_feeder + "," + str_distTransformer + "," + cableOperator_value + "," + this.pvt_NullToZero(p_obj_UserData.pbl_str_getData("newactivation", "SUPPLYPOINTS")) + "," + str_SeasonalCode + "," + str_ITCode + "," + str_GST_CODE + "," + str_ETAX_CODE + "," + str_FTAX_CODE + "," + str_STAX_CODE + "," + str_ITS_CODE + "," + str_RETAILERSALESTAX + "," + str_ADDITIONALSALESTAX + "," + str_ADVANCEINCOMETAX + "," + str_EDC + "," + int_IsStreetLight + "," + int_IsEITExempted + "," + str_STRNO + "," + int_Version + ")";
		str_value = "";
		if (str_ISNETMETERING.equals("Y")) {
			str_value = p_obj_UserData.pbl_str_getData("ACT_NOOFMETERS", "ISNETMETERING").equals("Y") ? "1" : "0";
		} else {
			str_value = "0";
		}

		this.m_str_MiscInfo_Query = "insert into tbl_miscinfo ( \nUMI_DOC_ID_REF, \n UMI_CUST_ID_REF, \n UMI_PRESENTOCCUPANT, \n UMI_SCC_ID_REF,\n UMI_GDC_ID_REF,UMI_CTA_ID_REF,\nUMI_NOOFTVSETS,UMI_NOOFACS,  \n UMI_METERRENT,UMI_SERVICERENT,UMI_TOTALOTHERCHARGES,UMI_TOTALSECURITY, \n UMI_SECURITYDATE,UMI_TOTALCAPITALCOST,UMI_VERSION,UMI_ISAMR) values(" + int_NextDocID + "," + "0," + this.pvt_MakeQueryValue(p_obj_UserData.pbl_str_getData("act_connectioninfo", "PRESENTOCCUPANT")) + "," + str_SCC + "," + str_GDC + "," + str_value + ",\n " + this.pvt_NullToZero(p_obj_UserData.pbl_str_getData("newactivation", "NOOFTVSETS")) + "," + this.pvt_NullToZero(p_obj_UserData.pbl_str_getData("newactivation", "NOOFACS")) + "," + this.pvt_NullToZero(p_obj_UserData.pbl_str_getData("newactivation", "METERRENT")) + "," + this.pvt_NullToZero(p_obj_UserData.pbl_str_getData("newactivation", "SERVICERENT")) + "," + this.pvt_NullToZero(str_TotalOC) + "," + this.pvt_NullToZero(str_Sec_Total) + "," + " case when to_date('" + str_Sec_DP_Date + "','YYYY-MM-DD') is null then null else to_date('" + str_Sec_DP_Date + "','YYYY-MM-DD') end ," + this.pvt_NullToZero(str_CC_Total) + "," + int_Version + ", CASE WHEN '" + str_IsAMR + "'='Y' THEN 1 ELSE 0 END)";

		while(p_obj_UserData.pbl_bln_isNextRowAvailable("cus_attributes")) {
			String str_AttrValue = p_obj_UserData.pbl_str_getData("cus_attributes", "VALUE");
			if (str_AttrValue != null && !str_AttrValue.trim().equals("") && !str_AttrValue.trim().equals("0")) {
				String str_CT_Detail_Query = "insert into tbl_customertypedetail (UCTD_DOC_ID_REF,UCTD_CUST_ID_REF,UCTD_CTA_ID_REF,UCTD_CAV_ID_REF,UCTD_VERSION) values(" + int_NextDocID + "," + "0," + p_obj_UserData.pbl_str_getData("cus_attributes", "ATTRIBUTE") + "," + str_AttrValue + "," + int_Version + ")";
				this.m_obj_CT_Queries.add(str_CT_Detail_Query);
			}
		}

		if (72 == int_TrfCode || 73 == int_TrfCode) {
			this.m_str_StreetLightInfo_Query = "insert into tbl_streetlightinfo (UCSLI_DOC_ID_REF,UCSLI_CUST_ID_REF,UCSLI_LENGTH,UCSLI_SLC_ID_REF,UCSLI_LINERATE,UCSLI_GRANDTOTALWATTAGE,UCSLI_VERSION) values(" + int_NextDocID + "," + "0," + p_obj_UserData.pbl_str_getData("act_streetlightcategory", "LINELENGTH") + "," + p_obj_UserData.pbl_str_getData("act_streetlightcategory", "STREETLIGHTCATEGORY") + "," + dbl_Rate + "," + int_GrandTotalWattage + "," + int_Version + ")";
		}
	}
}
