package com.lesco.process.process.cm;

import java.util.ArrayList;

/**
 * Port of the part of Compiere <code>org.compiere.mu.pbl_cls_MCODocument</code> (Meter Updates; decompiled from Compiere.jar, not in E:\cm)
 * that MR Finalize calls: pbl_bln_postMCO (posts a pending meter change order of a customer into TBL_MD_CUSTOMERMETERDETAILS inside the
 * caller's open transaction). Code below unchanged except the package; the other MCO methods belong to the Meter Updates windows.
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
public class pbl_cls_MCODocument extends pbl_cls_Document {
   public int RecordID = 0;
   int WindowNo;
   public int m_int_UserID = -1;
   public String AproveError = "";

   public pbl_cls_MCODocument(int user_id) {
      this.m_int_UserID = user_id;
   }

   public boolean pbl_bln_postMCO(pbl_cls_Document p_userDoc, int p_int_CustID) {
      String str_query = "SELECT billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1";
      p_userDoc.prt_vid_setQuery(str_query);
      int billcyc_id = 0;
      String str_meterNumber = "";

      try {
         billcyc_id = Integer.parseInt(p_userDoc.pbl_bln_executeQuery(1));
      } catch (Exception var16) {
      }

      String str_SelectDocQuery = "SELECT Max(doc_ID) DOC_ID FROM tbl_doc_index_mu_dataentry  INNER JOIN TBL_METERDETAILS_mu_dataentry ON UCMD_DOC_ID_REF = DOC_ID AND UCMD_VERSION = DOC_CURRENTVERSION  WHERE DOC_BILLCYC_ID_REF IN (" + billcyc_id + "," + (billcyc_id - 1) + ") AND UCMD_CUST_ID_REF = " + p_int_CustID + " AND doc_doct_id_ref = 36 AND doc_docs_id_ref = 10 AND doc_isposted = 0 ";
      if (!p_userDoc.pbl_bln_addNewTable("tbl_doc_Index", str_SelectDocQuery)) {
         System.out.println("\n\n\n\nNo MCO Exsist to be posted !!!");
         return false;
      } else if (p_userDoc.pbl_bln_isNextRowAvailable("tbl_doc_Index")) {
         String int_DOC_ID = p_userDoc.pbl_str_getData("tbl_doc_Index", "DOC_ID");

         try {
            if (Integer.parseInt(int_DOC_ID) == 0) {
               return false;
            }
         } catch (Exception ex) {
            ex.printStackTrace();
            return true;
         }

         String str_Update1 = "Update tbl_doc_index Set doc_isposted = 1,DOC_LASTACTION_TIMESTAMP=SYSTIMESTAMP ,DOC_BILLCYC_ID_REF = ( select BILLCYC_ID from tbl_md_billingcycles where billcyc_iscurrent = 1) where doc_id = " + int_DOC_ID;
         System.out.println(str_Update1);
         String str_SelectMRMeterQuery = "SELECT umrmd_cmd_meter_id_ref FROM tbl_mrmeterdetail_mu_dataentry WHERE umrmd_umrd_id_ref=  (select umrd_id from tbl_mrdetail_mu_dataentry where umrd_doc_id_ref=" + int_DOC_ID + " AND umrd_version=(Select DOC_CURRENTVERSION from tbl_doc_index_mu_dataentry where doc_id = " + int_DOC_ID + "))";
         if (!p_userDoc.pbl_bln_addNewTable("tbl_mrmeterdetail", str_SelectMRMeterQuery)) {
            System.out.println("\n\n\n\nCould Not Add tbl_mrmeterdetail Table !!!");
            return false;
         } else {
            String str_MeterNumberList;
            for(str_MeterNumberList = ""; p_userDoc.pbl_bln_isNextRowAvailable("tbl_mrmeterdetail"); str_MeterNumberList = str_MeterNumberList + "," + p_userDoc.pbl_str_getData("tbl_mrmeterdetail", "umrmd_cmd_meter_id_ref")) {
            }

            if (str_MeterNumberList.length() > 1) {
               str_MeterNumberList = str_MeterNumberList.substring(1);
            }

            String str_Update2 = "Update tbl_md_customermeterdetails Set cmd_meterstatus=-2 where cmd_meter_id in (" + str_MeterNumberList + ") and CMD_CUST_ID_REF = " + p_int_CustID + " ";
            ArrayList al_Meter_Queries = new ArrayList();
            String str_SelectMeterQuery = "SELECT * FROM tbl_meterdetails_mu_dataentry inner join tbl_doc_index_mu_dataentry on ucmd_doc_id_ref = doc_id and doc_currentversion = ucmd_version where  doc_id = " + int_DOC_ID;
            if (!p_userDoc.pbl_bln_addNewTable("tbl_meterdetails", str_SelectMeterQuery)) {
               System.out.println("\n\n\n\nMeter Not added to be posted !!!");
               return false;
            } else {
               while(p_userDoc.pbl_bln_isNextRowAvailable("tbl_meterdetails")) {
                  this.pvt_MakeQueryValue(p_userDoc.pbl_str_getData("tbl_meterdetails", "UCMD_METERNUMBER"));
                  String str_q = "SELECT CMD_METER_ID.nextval FROM dual";
                  int int_CMD_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(str_q);
                  al_Meter_Queries.add("insert into tbl_md_customermeterdetails(CMD_METER_ID,CMD_CUST_ID_REF,CMD_SETNO,CMD_METERCATEGORY,CMD_ISCOMBO,CMD_KVARHCODE,CMD_RESETNO,CMD_F_ID_REF,CMD_DT_ID_REF,CMD_METERNUMBER,CMD_ML_ID_REF,CMD_MANUF_ID_REF,CMD_MT_ID_REF,CMD_MULTIPLYINGFACTOR,CMD_METERRANGE,CMD_PRESENTREADING,CMD_METERSTATUS,CMD_MEMT_TYPE_ID_REF ,METERCODE,CMD_PREVIOUSREADING,CMD_PREVIOUSMETERSTATUS,CMD_LOCKTIMEREAD) values(" + int_CMD_ID + "," + p_int_CustID + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_setno") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_metercategory") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_iscombo") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_kvarhcode") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_resetno") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_f_id_ref") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_dt_id_ref") + ",'" + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_meternumber") + "'," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_ml_id_ref") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_manuf_id_ref") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_mt_id_ref") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_multiplyingfactor") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_meterrange") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_presentreading") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_meterstatus") + "," + p_userDoc.pbl_str_getData("tbl_meterdetails", "UCMD_MEMT_TYPE_ID_REF") + "," + "(SELECT lpad(MT_FUNCTION,2,0)||''||MT_BASE||''||MT_VOLTSPHASEWIRES||''||lpad(MT_AMPERES,2,0) FROM TBL_MD_METERTYPES WHERE MT_ID = " + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_mt_id_ref") + ")" + ",0,0,0)");
                  al_Meter_Queries.add("update tbl_meterdetails set ucmd_cmd_id_ref=" + int_CMD_ID + " where ucmd_doc_id_ref=" + int_DOC_ID + " and ucmd_setno=" + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_setno") + " and ucmd_metercategory=" + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_metercategory"));
                  al_Meter_Queries.add("update tbl_meterdetails_mu_dataentry set ucmd_cmd_id_ref=" + int_CMD_ID + " where ucmd_doc_id_ref=" + int_DOC_ID + " and ucmd_setno=" + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_setno") + " and ucmd_metercategory=" + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_metercategory"));
                  al_Meter_Queries.add("Update TBL_MD_CUSTOMERS Set CUST_F_ID_REF=" + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_f_id_ref") + ", CUST_DT_ID_REF=" + p_userDoc.pbl_str_getData("tbl_meterdetails", "ucmd_dt_id_ref") + ", TOTAL_KWH_METER=(select max(UCMD_SETNO) FROM tbl_meterdetails_MU_DATAENTRY where ucmd_doc_id_ref=" + int_DOC_ID + " AND UCMD_METERCATEGORY = 1 AND ucmd_version=(Select DOC_CURRENTVERSION from tbl_doc_index_MU_DATAENTRY where doc_id = " + int_DOC_ID + ")) where CUST_ID=" + p_userDoc.pbl_str_getData("tbl_meterdetails", "UCMD_CUST_ID_REF") + " ");
                  al_Meter_Queries.add("Update tbl_doc_index_mu_dataentry Set doc_isposted = 1,DOC_LASTACTION_TIMESTAMP=SYSTIMESTAMP ,DOC_BILLCYC_ID_REF = ( select BILLCYC_ID from tbl_md_billingcycles where billcyc_iscurrent = 1) where doc_id = " + int_DOC_ID);
               }

               p_userDoc.pbl_bln_AddToTransaction(str_Update1);
               boolean bln_IsUpdated = p_userDoc.pbl_bln_AddToTransaction(str_Update2);
               if (al_Meter_Queries != null && al_Meter_Queries.size() != 0) {
                  for(int i = 0; i < al_Meter_Queries.size(); ++i) {
                     if (bln_IsUpdated) {
                        bln_IsUpdated = p_userDoc.pbl_bln_AddToTransaction((String)al_Meter_Queries.get(i));
                     }
                  }
               }

               p_userDoc.pbl_vid_removeTable("tbl_doc_Index");
               p_userDoc.pbl_vid_removeTable("tbl_mrmeterdetail");
               p_userDoc.pbl_vid_removeTable("tbl_meterdetails");
               return bln_IsUpdated;
            }
         }
      } else {
         System.out.println("\n\n\n\nNo MCO Exsist to be posted !!!");
         return false;
      }
   }

   private String pvt_MakeQueryValue(String p_str_Val) {
      return p_str_Val != null && !p_str_Val.trim().equals("") ? "'" + p_str_Val + "'" : "null";
   }
}
