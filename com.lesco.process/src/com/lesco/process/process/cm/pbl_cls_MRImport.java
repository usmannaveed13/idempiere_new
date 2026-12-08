// Port of Compiere org.compiere.apps.cm.pbl_cls_MRImport, taken from the decompiled Compiere.jar (03 Aug 2026; the team lead source is older). Unchanged except
// the package and the lines marked "iDempiere:" (file / folder chooser = browser upload / download, question boxes, window calls).
package com.lesco.process.process.cm;

import java.awt.Component;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.Enumeration;
import java.util.Vector;
import javax.swing.Icon;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import org.compiere.process.ProcessInfo;
import org.compiere.process.SvrProcess;

public class pbl_cls_MRImport extends SvrProcess {
   /** iDempiere: Compiere doIt is legacyDoIt; its result is converted by CmProcessInfo, file dialogs by CmWebFile */
   protected String doIt() throws Exception {
      int pid = getProcessInfo().getAD_Process_ID();
      if (pid == 1002163)
         throw new org.adempiere.exceptions.AdempiereException("Import MR (AMR) reads the external AMR database with its own login: not available in iDempiere (team-lead decision).");
      if (pid != 1001669 && pid != 1002019 && pid != 1001869 && pid != 1001871)
         throw new org.adempiere.exceptions.AdempiereException("Process " + pid + " is not ported (not used in Compiere in 2026).");
      CmWebFile.begin(getProcessInfo());
      try {
         return CmProcessInfo.run(getProcessInfo(), this::legacyDoIt);
      } finally {
         CmWebFile.end();
      }
   }

   int m_int_recID;
   int m_int_UserID;
   int m_int_OU_ID;
   int m_int_pid = 0;
   int m_int_DocID = 0;
   int m_bill_month = 0;
   int m_next_billmonth = 0;
   int int_doc_id_ref = 0;
   File file = null;
   String path = "";
   int mr_doc_id = 0;
   int batch = 0;
   int subd = 0;
   int status = 0;
   int int_doct_id = 0;
   int div_code = 0;
   String mr_month = "";
   Vector<CustomerMRData> Cust_mr_info = new Vector();
   CmProcessInfo m_pi; // iDempiere: was ProcessInfo
   pbl_cls_Document m_userDoc = new pbl_cls_Document();
   String str_query;
   String massage = "";

   protected void prepare() {
   }

   protected String legacyDoIt() throws Exception {
      this.m_pi = new CmProcessInfo(this.getProcessInfo()); // iDempiere: was getProcessInfo()
      this.m_int_pid = this.m_pi.getAD_Process_ID();
      this.m_int_recID = CmProcessInfo.headerId(this.getProcessInfo()); // iDempiere: header id in both views
      this.m_int_UserID = this.getAD_User_ID();
      if (this.m_int_pid == 1002197) {
         cls_MRMigration obj = new cls_MRMigration();
         String str_Path = obj.pbl_str_GetFilePath_MM();
         String return_message = obj.copyData_ofMobileMissMatch(str_Path, this.m_int_recID, this.m_int_UserID);
         return return_message;
      } else {
         if (this.m_int_pid == 1002199) {
            int batchno = 0;
            int office_code = 0;
            System.out.println(" Show all data process started here ........... By Najib  ");
            String selec_filter = "select BATCH , NVL(OFFICE_CODE,0)  from MM_FILTER_TAB1 WHERE TAB1_ID  =  " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(selec_filter);
            batchno = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
            office_code = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
            String delet_q = "delete from MM_SHOWDETAIL_TAB WHERE TAB1_ID = " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(delet_q);
            this.m_userDoc.pbl_bln_executeQuery();
            String query_insertion = " INSERT INTO MM_SHOWDETAIL_TAB ( TAB1_ID, \n   MM_SHOWDETAIL_TAB_ID, \n    AD_CLIENT_ID,\tAD_ORG_ID,ISACTIVE,CREATED,UPDATED,\tCREATEDBY,UPDATEDBY , \n    BATCH, \n     SUBDIV_CODE, \n     CONSUMERNO , IMPORT_TIME , IMPORT_BY )  \n    SELECT " + this.m_int_recID + "  RECORD_ID , MM_SHOWDETAIL_TAB_seq.nextval TAB_SHOW_DETAIL, \n " + "   0,0,'Y',sysdate,sysdate,0,0 , \n " + "   lpad(MM_B_NO,2,0) , MM_OU_CODE , lpad( MM_CONSUMERNO,7,0) , MM_TIMESTAMP,   NAME  \n " + "   FROM TBL_MD_MOBILEMISSMATCHES  \n " + " INNER JOIN AD_USER ON MM_USR_ID_REF = AD_USER_ID \n " + "   INNER JOIN VU_SUBDIV_HIERARCHY ON MM_OU_CODE = SUBDIV_CODE  \n " + "  WHERE  ( SUBDIV_ID = " + office_code + " OR  DIV_ID = " + office_code + " OR  CIR_ID = " + office_code + " OR REG_ID = " + office_code + ") AND MM_B_NO = " + batchno + " and MM_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) \n ";
            this.m_userDoc.prt_vid_setQuery(query_insertion);
            this.m_userDoc.pbl_bln_executeQuery();
            this.m_pi.refreshWindow(0);
            this.m_pi.refreshWindow(1);
            this.m_pi.refreshWindow(2);
         }

         if (this.m_int_pid == 1002207) {
            int batchno = 0;
            int office_code = 0;
            System.out.println(" Show all Audit data process started here ........... By Najib  ");
            String selec_filter = "select BATCH , NVL(OFFICE_CODE,0)  from MM_AUDITFILTER_TAB1 WHERE MM_AUDITFILTER_TAB1_ID  =  " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(selec_filter);
            batchno = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
            office_code = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
            String delet_q = "delete from MM_SHOWDETAIL_AUDIT_TAB WHERE MM_AUDITFILTER_TAB1_ID = " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(delet_q);
            this.m_userDoc.pbl_bln_executeQuery();
            String query_insertion = " INSERT INTO MM_SHOWDETAIL_AUDIT_TAB (  \n  MM_AUDITFILTER_TAB1_ID,  MM_SHOWDETAIL_AUDIT_TAB_ID, \n  AD_CLIENT_ID,\tAD_ORG_ID,ISACTIVE,CREATED,UPDATED,\tCREATEDBY,UPDATEDBY , \n  MM_BATCH,  SUBDIV_CODE, MR_DOC_ID, IS_AUDIT_ATTENDED,  MR_BYPE)  \n  SELECT \n  " + this.m_int_recID + "  RECORD_ID ,MM_SHOWDETAIL_TAB_seq.nextval , \n " + " 0,0,'Y',sysdate,sysdate,0,0 ,  \n " + " MR_B_ID_rEF , SUBDIV_CODE ,  \n " + " MR_DOC_ID_REF , CASE WHEN  MR_ISCLEAR = 0 THEN 'N' ELSE 'Y' END  ,CASE WHEN MR_DOCT_ID_REF = 4 THEN 'General' WHEN MR_DOCT_ID_REF = 5 THEN 'Ind. (upto 500KW)' ELSE 'Ind. (over 500KW)' END AS MR_TYPE   \n " + " FROM TBL_MRDOCUMENTS \n " + " INNER JOIN VU_SUBDIV_HIERARCHY ON SUBDIV_ID = MR_OU_ID_rEF  \n " + " WHERE MR_BILLCYC_ID_rEF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) AND ( SUBDIV_ID = " + office_code + " OR  DIV_ID = " + office_code + " OR  CIR_ID = " + office_code + " OR REG_ID = " + office_code + ") AND MR_B_ID_REF = " + batchno + " \n ";
            this.m_userDoc.prt_vid_setQuery(query_insertion);
            this.m_userDoc.pbl_bln_executeQuery();
            this.m_pi.refreshWindow(0);
            this.m_pi.refreshWindow(1);
            this.m_pi.refreshWindow(2);
         }

         if (this.m_int_pid == 1002203) {
            System.out.println(" cancel  process stated here ............ by Najib");
            System.out.println(" cancel  process stated here ............ by Najib");
            String delet_q = "delete from MM_SHOWDETAIL_TAB WHERE TAB1_ID = " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(delet_q);
            this.m_userDoc.pbl_bln_executeQuery();
            String UPDATE_FILTER = "UPDATE MM_FILTER_TAB1 SET   OFFICE_CODE = NULL , BATCH = NULL WHERE  TAB1_ID = " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(UPDATE_FILTER);
            this.m_userDoc.pbl_bln_executeQuery();
            this.m_pi.refreshWindow(0);
            this.m_pi.refreshWindow(1);
            this.m_pi.refreshWindow(2);
         }

         if (this.m_int_pid == 1002209) {
            System.out.println(" cancel AUDIT PROCESS  process stated here ............ by Najib");
            System.out.println(" cancel AUDIT PROCESS  process stated here ............ by Najib");
            System.out.println(" cancel AUDIT PROCESS  process stated here ............ by Najib");
            String delet_q = "delete from MM_SHOWDETAIL_AUDIT_TAB WHERE MM_AUDITFILTER_TAB1_ID = " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(delet_q);
            this.m_userDoc.pbl_bln_executeQuery();
            String UPDATE_FILTER = "UPDATE MM_AUDITFILTER_TAB1 SET   OFFICE_CODE = NULL , BATCH = NULL WHERE  MM_AUDITFILTER_TAB1_ID = " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(UPDATE_FILTER);
            this.m_userDoc.pbl_bln_executeQuery();
            this.m_pi.refreshWindow(0);
            this.m_pi.refreshWindow(1);
            this.m_pi.refreshWindow(2);
         }

         if (this.m_int_pid == 1002201) {
            System.out.println(" clear   process stated here ............ by Najib");
            System.out.println(" clear  process stated here ............  by Najib");
            int batchno = 0;
            int office_code = 0;
            String selec_filter = "select BATCH , NVL(OFFICE_CODE,0)  from MM_FILTER_TAB1 WHERE TAB1_ID  =  " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(selec_filter);
            batchno = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
            office_code = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
            String inserstionQ = " INSERT INTO TBL_MOBILEMISSMATCHES \n    SELECT * FROM TBL_MD_MOBILEMISSMATCHES WHERE MM_OU_CODE IN (SELECT SUBDIV_CODE FROM VU_SUBDIV_HIERARCHY  \n  WHERE   ( SUBDIV_ID = " + office_code + " OR  DIV_ID = " + office_code + " OR  CIR_ID = " + office_code + " OR REG_ID = " + office_code + ")) AND  MM_B_NO = " + batchno + " ";
            String DeleteQuery = "DELETE FROM TBL_MD_MOBILEMISSMATCHES WHERE MM_OU_CODE IN (SELECT SUBDIV_CODE FROM VU_SUBDIV_HIERARCHY \n  WHERE   ( SUBDIV_ID = " + office_code + " OR  DIV_ID = " + office_code + " OR  CIR_ID = " + office_code + " OR REG_ID = " + office_code + ")) AND  MM_B_NO = " + batchno + " ";
            String delet_q = "delete from MM_SHOWDETAIL_TAB WHERE TAB1_ID = " + this.m_int_recID;
            String UPDATE_FILTER = "UPDATE MM_FILTER_TAB1 SET   OFFICE_CODE = NULL , BATCH = NULL WHERE  TAB1_ID = " + this.m_int_recID;
            boolean bln_IsExecuted = true;
            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_StartTransaction();
            }

            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_AddToTransaction(inserstionQ);
            }

            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_AddToTransaction(DeleteQuery);
            }

            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_AddToTransaction(delet_q);
            }

            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_AddToTransaction(UPDATE_FILTER);
            }

            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_CommitTransaction();
            }

            if (bln_IsExecuted) {
               this.m_pi.refreshWindow(0);
               this.m_pi.refreshWindow(1);
               this.m_pi.refreshWindow(2);
               return " Record Clair Successfully............  ";
            }
         }

         if (this.m_int_pid == 1002211) {
            System.out.println(" IS ATTEND   process stated here ............ by Najib");
            System.out.println(" IS ATTEND   process stated here ............ by Najib");
            int batchno = 0;
            int office_code = 0;
            String selec_filter = "select BATCH , NVL(OFFICE_CODE,0)  from MM_AUDITFILTER_TAB1 WHERE MM_AUDITFILTER_TAB1_ID  =  " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(selec_filter);
            batchno = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
            office_code = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
            String updatedetail = "UPDATE MM_SHOWDETAIL_AUDIT_TAB SET IS_AUDIT_ATTENDED = 'Y' WHERE MM_AUDITFILTER_TAB1_ID  = " + this.m_int_recID;
            String UPDATE_FILTER = "UPDATE  TBL_MRDOCUMENTS SET MR_ISCLEAR = 1  WHERE MR_B_ID_REF = " + batchno + " AND MR_BILLCYC_ID_REF = ( SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 )  AND MR_OU_ID_REF  IN ( \n " + "  SELECT  SUBDIV_ID FROM VU_SUBDIV_HIERARCHY \n " + "  WHERE ( SUBDIV_ID = " + office_code + " OR  DIV_ID = " + office_code + " OR  CIR_ID = " + office_code + " OR REG_ID = " + office_code + "))  \n ";
            String updateButton = " UPDATE MM_AUDIT_BUTTON_TAB SET    CLEAR_MISMATCH  = NULL , CANCEL_BUTTON = NULL WHERE MM_AUDITFILTER_TAB1_ID = " + this.m_int_recID;
            boolean bln_IsExecuted = true;
            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_StartTransaction();
            }

            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_AddToTransaction(updatedetail);
            }

            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_AddToTransaction(UPDATE_FILTER);
            }

            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_AddToTransaction(updateButton);
            }

            if (bln_IsExecuted) {
               bln_IsExecuted = this.m_userDoc.pbl_bln_CommitTransaction();
            }

            if (bln_IsExecuted) {
               this.m_pi.refreshWindow(0);
               this.m_pi.refreshWindow(1);
               this.m_pi.refreshWindow(2);
               return " Attended Successfully...........  ";
            }
         }

         if (this.m_int_pid == 1001669) {
            String batchNo = "";
            String subdivCode = "";
            String consumerNo = "";
            int currentversion = 0;
            System.out.println();
            String query = "SELECT BILLING_CYCLE , ACR_DOC_ID_REF , batchno , subdiv FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(query);

            try {
               this.mr_month = this.m_userDoc.pbl_bln_executeQuery(1);
               this.mr_doc_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
               this.batch = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
               this.subd = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(4));
            } catch (Exception ex) {
               ex.printStackTrace();
               return "RtnError: MR Import Failure.";
            }

            System.out.println("MR Month Is ================== " + this.mr_month);
            System.out.println("MR Document Is ================== " + this.mr_doc_id);
            String q = " SELECT DOC_DOCS_ID_REF , DOC_DOCT_ID_REF , DOC_CURRENTVERSION  FROM TBL_DOC_INDEX WHERE DOC_ID = " + this.mr_doc_id;
            this.m_userDoc.prt_vid_setQuery(q);

            try {
               this.status = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
               this.int_doct_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
               currentversion = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
            } catch (Exception e) {
               e.printStackTrace();
            }

            System.out.println("MR Stataus = " + this.status);
            if (this.status != 2 && this.status != 17 && this.status != 58) {
               System.out.println("..........MR OF THIS BATCH ALLREADY IMPORTED.........");
               return "RtnError: MR OF THIS BATCH ALLREADY IMPORTED.";
            }

            if (this.status != 17 && this.int_doct_id == 4) {
               int dialogButton = 0;
               int dialogResult = CmWebFile.confirm("There is Some Data Allready Entered , DO YOu Want To Re Import This File Again ");
               if (dialogResult != 0) {
                  System.out.println("You Are Not Interested In Re Importing File , SO Stop Here :");
                  return "";
               }

               System.out.println("Granted Permission of Re Importing ,  SO GO Ahead");
            }

            if (this.status != 17 && this.int_doct_id == 5) {
               int dialogButton = 0;
               int dialogResult = CmWebFile.confirm("There is Some Data Allready Entered , DO YOu Want To Re Import This File Again ");
               if (dialogResult != 0) {
                  System.out.println("You Are Not Interested In Re Importing File , SO Stop Here :");
                  return "";
               }

               System.out.println("Granted Permission of Re Importing ,  SO GO Ahead");
            }

            if (this.status != 17 && this.int_doct_id == 6) {
               int dialogButton = 0;
               int dialogResult = CmWebFile.confirm("There is Some Data Allready Entered , DO YOu Want To Re Import This File Again ");
               if (dialogResult != 0) {
                  System.out.println("You Are Not Interested In Re Importing File , SO Stop Here :");
                  return "";
               }

               System.out.println("Granted Permission of Re Importing ,  SO GO Ahead");
            }

            String str_string1 = "SELECT UUSR_OU_ID_REF FROM TBL_USERS WHERE UUSR_ID = " + this.m_int_UserID;

            try {
               pbl_cls_CMDocument cmdoc_doc = new pbl_cls_CMDocument();
               cmdoc_doc.prt_vid_setQuery(str_string1);
               this.m_int_OU_ID = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
            } catch (Exception var40) {
               this.m_int_OU_ID = 0;
            }

            this.str_query = "SELECT TO_CHAR(BILLCYC_MONTH,'YYYYMM') FROM TBL_MD_BILLINGCYCLES  WHERE  to_char(BILLCYC_MONTH,'Month yyyy') = '" + this.mr_month + "'";
            this.m_userDoc.prt_vid_setQuery(this.str_query);

            try {
               this.m_bill_month = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
            } catch (Exception ex) {
               ex.printStackTrace();
               return "RtnError: MR Import Failure.";
            }

            System.out.println("Billing Month  = " + this.m_bill_month);
            cls_MRMigration obj = new cls_MRMigration();
            String str_Path = "";
            if (this.int_doct_id == 4) {
               str_Path = obj.pbl_str_GetFilePath();
            }

            if (this.int_doct_id == 5 || this.int_doct_id == 6) {
               str_Path = obj.pbl_str_GetFilePath_MDI();
            }

            if (str_Path.equals("")) {
               return "RtnError: File Path is not Correct";
            }

            if (this.batch != Integer.parseInt(obj.str_BatchNo) || this.subd != Integer.parseInt(obj.str_Subdiv_code)) {
               System.out.println("Dat File Batch No " + obj.str_BatchNo + " AND SUBDIV" + obj.str_Subdiv_code + " IS NOT MATCHED WITH GIVEN BATCH NO " + this.batch + " AND SUBDIV " + this.subd + " ..");
               return "RtnError: Dat File Batch No " + obj.str_BatchNo + " AND SUBDIV" + obj.str_Subdiv_code + " IS NOT MATCHED WITH GIVEN BATCH NO " + this.batch + " AND SUBDIV " + this.subd + " .";
            }

            if (this.int_doct_id == 4) {
               this.str_query = "SELECT DOC_ID \n FROM TBL_DOC_INDEX \n INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF \n INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF \n WHERE DOC_DOCT_ID_REF in( 4 )\n AND DOC_DOCS_ID_REF IN (17,2,58) \n AND TO_CHAR(BILLCYC_MONTH,'YYYYMM') = " + this.m_bill_month + " \n" + " AND DOCE_CUST_ID_REF = 0 \n" + " AND DOCE_B_ID_REF = " + obj.str_BatchNo + " \n" + " AND OU_CODE =  " + obj.str_Subdiv_code;
            }

            if (this.int_doct_id == 5) {
               this.str_query = "SELECT DOC_ID \n FROM TBL_DOC_INDEX \n INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF \n INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF \n WHERE DOC_DOCT_ID_REF in( 5 )\n AND DOC_DOCS_ID_REF IN (17,2,58) \n AND TO_CHAR(BILLCYC_MONTH,'YYYYMM') = " + this.m_bill_month + " \n" + " AND DOCE_CUST_ID_REF = 0 \n" + " AND DOCE_B_ID_REF = " + obj.str_BatchNo + " \n" + " AND OU_CODE =  " + obj.str_Subdiv_code;
            }

            if (this.int_doct_id == 6) {
               this.str_query = "SELECT DOC_ID \n FROM TBL_DOC_INDEX \n INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF \n INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF \n WHERE DOC_DOCT_ID_REF in( 6 )\n AND DOC_DOCS_ID_REF IN (17,2,58) \n AND TO_CHAR(BILLCYC_MONTH,'YYYYMM') = " + this.m_bill_month + " \n" + " AND DOCE_CUST_ID_REF = 0 \n" + " AND DOCE_B_ID_REF = " + obj.str_BatchNo + " \n" + " AND OU_CODE =  " + obj.str_Subdiv_code;
            }

            System.out.println("query for getting document =========    " + this.str_query);
            this.m_userDoc.prt_vid_setQuery(this.str_query);

            try {
               this.int_doc_id_ref = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
            } catch (Exception ex) {
               ex.printStackTrace();
               this.int_doc_id_ref = 0;
            }

            if (this.int_doc_id_ref == 0) {
               return "RtnError: Invalid Document Status for MR Import.";
            }

            System.out.println("document id for updation is ...... " + this.int_doc_id_ref);
            System.out.println(" patch is " + str_Path + " \t Doc_id is " + this.int_doc_id_ref + " \tm_Record_id is " + this.m_int_recID + " \tuser id is    " + this.m_int_UserID + " \t" + " m_int_OU_ID is " + this.m_int_OU_ID + " \t int_doct_id is " + this.int_doct_id + " \t currentversion is  " + currentversion + " \t status is " + this.status);
            String str_rtn = obj.copyData_ofPITC(str_Path, this.int_doc_id_ref, this.m_int_recID, this.m_userDoc, this.batch, this.subd, this.m_int_UserID, this.m_int_OU_ID, this.int_doct_id, currentversion, this.status);
            System.out.println("return value from copy data  = " + str_rtn);
            this.massage = str_rtn;
            this.m_pi.refreshWindow(0);
            this.m_pi.refreshWindow(1);
            this.m_pi.refreshWindow(2);
         } else if (this.m_int_pid == 1002163) {
            System.out.println(" import AMR DATA Process stating here .............     ");
            System.out.println("*************************************************");
            System.out.println("*     \t\tAMR Importing here \t\t        \t*");
            System.out.println("*************************************************");
            String batchNo = "";
            String subdivCode = "";
            String consumerNo = "";
            int currentversion = 0;
            System.out.println();
            String query = "SELECT BILLING_CYCLE , ACR_DOC_ID_REF , batchno , subdiv FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(query);

            try {
               this.mr_month = this.m_userDoc.pbl_bln_executeQuery(1);
               this.mr_doc_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
               this.batch = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
               this.subd = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(4));
            } catch (Exception ex) {
               ex.printStackTrace();
               return "RtnError: MR Import Failure.";
            }

            System.out.println("MR Month Is ================== " + this.mr_month);
            System.out.println("MR Document Is ================== " + this.mr_doc_id);
            String q = " SELECT DOC_DOCS_ID_REF , DOC_DOCT_ID_REF , DOC_CURRENTVERSION  FROM TBL_DOC_INDEX WHERE DOC_ID = " + this.mr_doc_id;
            this.m_userDoc.prt_vid_setQuery(q);

            try {
               this.status = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
               this.int_doct_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
               currentversion = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
            } catch (Exception e) {
               e.printStackTrace();
            }

            System.out.println("MR Stataus = " + this.status);
            if (this.status != 2 && this.status != 17 && this.status != 58 && this.status != 7) {
               System.out.println("..........MR OF THIS BATCH ALLREADY IMPORTED.........");
               return "RtnError: MR OF THIS BATCH ALLREADY IMPORTED.";
            }

            if (this.status != 17 && this.int_doct_id == 4) {
               int dialogButton = 0;
               int dialogResult = CmWebFile.confirm("There is Some Data Allready Entered , DO YOu Want To Re Import This File Again ");
               if (dialogResult != 0) {
                  System.out.println("You Are Not Interested In Re Importing File , SO Stop Here :");
                  return "";
               }

               System.out.println("Granted Permission of Re Importing ,  SO GO Ahead");
            }

            if (this.status != 17 && this.int_doct_id == 5) {
               int dialogButton = 0;
               int dialogResult = CmWebFile.confirm("There is Some Data Allready Entered , DO YOu Want To Re Import This File Again ");
               if (dialogResult != 0) {
                  System.out.println("You Are Not Interested In Re Importing File , SO Stop Here :");
                  return "";
               }

               System.out.println("Granted Permission of Re Importing ,  SO GO Ahead");
            }

            if (this.status != 17 && this.int_doct_id == 6) {
               int dialogButton = 0;
               int dialogResult = CmWebFile.confirm("There is Some Data Allready Entered , DO YOu Want To Re Import This File Again ");
               if (dialogResult != 0) {
                  System.out.println("You Are Not Interested In Re Importing File , SO Stop Here :");
                  return "";
               }

               System.out.println("Granted Permission of Re Importing ,  SO GO Ahead");
            }

            String str_string1 = "SELECT UUSR_OU_ID_REF FROM TBL_USERS WHERE UUSR_ID = " + this.m_int_UserID;

            try {
               pbl_cls_CMDocument cmdoc_doc = new pbl_cls_CMDocument();
               cmdoc_doc.prt_vid_setQuery(str_string1);
               this.m_int_OU_ID = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
            } catch (Exception var35) {
               this.m_int_OU_ID = 0;
            }

            this.str_query = "SELECT TO_CHAR(BILLCYC_MONTH,'YYYYMM') FROM TBL_MD_BILLINGCYCLES  WHERE  to_char(BILLCYC_MONTH,'Month yyyy') = '" + this.mr_month + "'";
            this.m_userDoc.prt_vid_setQuery(this.str_query);

            try {
               this.m_bill_month = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
            } catch (Exception ex) {
               ex.printStackTrace();
               return "RtnError: MR Import Failure.";
            }

            System.out.println("Billing Month  = " + this.m_bill_month);
            cls_MRMigration obj = new cls_MRMigration();
            if (this.int_doct_id == 4) {
               this.str_query = "SELECT DOC_ID \n FROM TBL_DOC_INDEX \n INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF \n INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF \n WHERE DOC_DOCT_ID_REF in( 4 )\n AND DOC_DOCS_ID_REF IN (17,2,58,7) \n AND TO_CHAR(BILLCYC_MONTH,'YYYYMM') = " + this.m_bill_month + " \n" + " AND DOCE_CUST_ID_REF = 0 \n" + " AND DOCE_B_ID_REF = " + this.batch + " \n" + " AND OU_CODE =  " + this.subd;
            }

            if (this.int_doct_id == 5) {
               this.str_query = "SELECT DOC_ID \n FROM TBL_DOC_INDEX \n INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF \n INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF \n WHERE DOC_DOCT_ID_REF in( 5 )\n AND DOC_DOCS_ID_REF IN (17,2,58,7) \n AND TO_CHAR(BILLCYC_MONTH,'YYYYMM') = " + this.m_bill_month + " \n" + " AND DOCE_CUST_ID_REF = 0 \n" + " AND DOCE_B_ID_REF = " + this.batch + " \n" + " AND OU_CODE =  " + this.subd;
            }

            if (this.int_doct_id == 6) {
               this.str_query = "SELECT DOC_ID \n FROM TBL_DOC_INDEX \n INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF \n INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF \n WHERE DOC_DOCT_ID_REF in( 6 )\n AND DOC_DOCS_ID_REF IN (17,2,58,7) \n AND TO_CHAR(BILLCYC_MONTH,'YYYYMM') = " + this.m_bill_month + " \n" + " AND DOCE_CUST_ID_REF = 0 \n" + " AND DOCE_B_ID_REF = " + this.batch + " \n" + " AND OU_CODE =  " + this.subd;
            }

            System.out.println("query for getting document =========    " + this.str_query);
            this.m_userDoc.prt_vid_setQuery(this.str_query);

            try {
               this.int_doc_id_ref = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
            } catch (Exception ex) {
               ex.printStackTrace();
               this.int_doc_id_ref = 0;
            }

            if (this.int_doc_id_ref == 0) {
               return "RtnError: Invalid Document Status for MR Import.";
            }

            String str_rtn = obj.copyData_ofAMR(this.m_bill_month, this.int_doc_id_ref, this.m_int_recID, this.m_userDoc, this.batch, this.subd, this.m_int_UserID, this.m_int_OU_ID, this.int_doct_id, currentversion, this.status);
            System.out.println("return value from copy data  = " + str_rtn);
            this.massage = str_rtn;
            this.m_pi.refreshWindow(0);
            this.m_pi.refreshWindow(1);
            this.m_pi.refreshWindow(2);
         } else if (this.m_int_pid == 1002019) {
            System.out.println("*************************************************");
            System.out.println("*     \tGenerating DAT File\t\t\t        \t*");
            System.out.println("*************************************************");
            System.out.println(" BILLCYC ID **********************  BY NAJIB ");
            String Str_billcyc_id = "    SELECT DISTINCT  TBL_DOC_INDEX.DOC_BILLCYC_ID_REF \n  FROM TBL_DOC_INDEX \n INNER JOIN MR_K_TAB1 ON MR_K_TAB1.ACR_DOC_ID_REF    = TBL_DOC_INDEX.DOC_ID \n    WHERE MR_K_TAB1.MR_K_TAB1_ID =  " + this.m_int_recID;
            this.m_userDoc.prt_vid_setQuery(Str_billcyc_id);
            int int_billcyc_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
            System.out.println(" BILLCYC ID **********************" + int_billcyc_id + "##########################   ");
            System.out.println(" BILLCYC ID **********************" + int_billcyc_id + "##########################   ");
            System.out.println(" BILLCYC ID **********************" + int_billcyc_id + "##########################   ");
            String str = " select DOC_ID,BATCHNO,SUBDIV from MR_K_TAB1 where MR_K_TAB1_ID = " + this.m_int_recID;
            int batch = 0;
            int subdiv = 0;
            int billcyc = 0;
            int docid = 0;
            int doc_type = 0;
            int month = 0;
            int year = 0;
            this.m_userDoc.prt_vid_setQuery(str);

            try {
               docid = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
               batch = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
               subdiv = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
            } catch (Exception e) {
               e.printStackTrace();
            }

            System.out.println("doc_id=" + Integer.toString(docid) + " batch=" + Integer.toString(batch) + " subdiv=" + Integer.toString(subdiv));
            String query = " select NVL(doc_doct_id_ref,0) ,  to_char(billcyc_month , 'mm')  , to_char(billcyc_month , 'yyyy') \n from tbl_doc_index  inner join tbl_md_billingcycles on doc_billcyc_id_ref = billcyc_id \t\n where doc_docs_id_ref not in (3,6) and doc_id =" + docid;

            try {
               this.m_userDoc.prt_vid_setQuery(query);
               doc_type = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
               month = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
               year = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
               System.out.println("doc_t:" + doc_type);
            } catch (Exception e) {
               e.printStackTrace();
            }

            System.out.println("Documnet type is -=====  " + doc_type);
            System.out.println("billing Month is -=====  " + month);
            System.out.println("billing year is -=====  " + year);
            if (doc_type == 0) {
               this.massage = "RtnError: Export Failure MR Is Not In Pre-Enter Generated State .. ";
               return this.massage;
            }

            if (doc_type != 4 && doc_type != 5 && doc_type != 6) {
               this.massage = "RtnError: Export Failure Doc is not of type Genral, Industrial (under 500kwh) or (Above 500kwh)";
               return this.massage;
            }

            String str_data_qry = "";
            if (doc_type == 4) {
               str_data_qry = "SELECT \n 0|| \n TRIM(TO_CHAR(BILLCYC_MONTH,'YYYYMM'))|| \n LPAD(CUST_B_ID_REF,2,0)|| \n OU_CODE|| \n LPAD(CUST_B_ID_REF,2,0)|| \n LPAD(CUST_CONSUMERNO,7,0)|| \n RPAD(SUBSTR(CUST_NAME,1,30),30,' ')|| \n RPAD(SUBSTR(NVL(CUST_RELATIONNAME,' '),1,30),30,' ')|| \n RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' ')|| \n RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' ')|| \n lpad(MAX(CASE  WHEN TRIM(FNC_GET_VALID_CELLNO(CUST_CELL, CUST_CELL1, CUST_CELL2, CUST_CELL3, CUST_CELL4)) IS NULL  THEN '            ' ELSE SUBSTR(TRIM(FNC_GET_VALID_CELLNO(CUST_CELL, CUST_CELL1, CUST_CELL2, CUST_CELL3, CUST_CELL4)), 1, 4) || '*****' || SUBSTR(TRIM(FNC_GET_VALID_CELLNO(CUST_CELL, CUST_CELL1, CUST_CELL2, CUST_CELL3, CUST_CELL4)), 10) END),12,0)|| \n LPAD(TRF_CODE,2,0)|| \n LPAD(NVL(TRIM(TO_CHAR(CUST_CNG_REF_MONTH,'YYYYMM')),'000000'),6,0)|| \n NVL(TRIM(REPLACE(CASE WHEN CUST_OLD_REFNO = 'null' THEN NULL ELSE CUST_OLD_REFNO END  ,'-','')),'00000000000000')|| \n LPAD(NVL(TRIM(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD')),'00000000'),8,0)|| \n 0|| \n MAX(TRIM(TO_CHAR(CUST_LOAD,'00000.00')))|| \n LPAD(NVL(CUST_NOOFACS,0),2,0)|| \n NVL(CUST_SEASONALCODE,0)|| \n LPAD(NVL(CUST_SEASONANAGE,0),2,0)|| \n LPAD(NVL(GDC_CODE,0),5,0)|| \n LPAD(NVL(SCC_CODE,0),4,0)|| \n LPAD(NVL(CUST_NOOFTVSETS,0),3,0)|| \n NVL(CUST_RURALURBAN,0)|| \n NVL(CUST_ELECTRICITYDUTY,0)|| \n NVL(CUST_INCOMETAXCODE,0)|| \n MAX(NVL(CASE WHEN CMD_SETNO = 1 THEN ML_CODE END,' '))|| \n MAX(NVL(CMD_SETNO,1))|| \n '000'|| \n LPAD(NVL(CDI_DEFAULTISSUENO,0),14,0)|| \n LPAD(NVL(TO_CHAR(CDI_DEFAULTISSUEDATE,'YYYYMMDD'),'00000000'),8,0)|| \n LPAD(NVL(TO_CHAR(CDI_DEFAULTEXECUTIONDATE ,'YYYYMMDD'),'00000000'),8,0)|| \n CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (0,1) THEN '0' WHEN TBL_MD_CUSTOMERS.CUST_STATUS = 3 THEN 'R' ELSE 'M' END|| \n NVL(CDI_DEFAULTLEVEL,0)|| \n LPAD(NVL(TO_CHAR(CDI_RECONNECTIONDATE ,'YYYYMMDD'),'00000000'),8,0)|| \n MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0' || \n    MAX(LPAD(nvl( (CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN  CASE WHEN METER_SEQ = 1 THEN MR_K_TAB2.CORRES_MONTH_UNITS ELSE 0 END  ELSE 0 END) ,'000000000'),9,0)) || \n   MAX( LPAD((CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN \n   NVL( FNC_AVG( UNITS_KWH1_1, UNITS_KWH1_2,UNITS_KWH1_3,UNITS_KWH1_4,UNITS_KWH1_5,UNITS_KWH1_6, \n   UNITS_KWH1_7,UNITS_KWH1_8,UNITS_KWH1_9,UNITS_KWH1_10,UNITS_KWH1_11, UNITS_KWH1_12),'000000000') ELSE 0 END),9,0)) || \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n '000000000000000000000000'|| \n  MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n '0'|| \n '000000000'|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0' || \n MAX(LPAD( nvl( (CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN  CASE WHEN METER_SEQ = 2 THEN MR_K_TAB2.CORRES_MONTH_UNITS ELSE 0 END  ELSE 0 END),'000000000'),9,0)) || \n MAX( LPAD((CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN \n NVL( FNC_AVG( UNITS_KWH1_1, UNITS_KWH1_2,UNITS_KWH1_3,UNITS_KWH1_4,UNITS_KWH1_5,UNITS_KWH1_6, \n UNITS_KWH1_7,UNITS_KWH1_8,UNITS_KWH1_9,UNITS_KWH1_10,UNITS_KWH1_11, UNITS_KWH1_12),'000000000') ELSE 0 END),9,0)) || \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n  '000000000000000000000000'|| \n  MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n '0'|| \n '000000000'|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0000000000000000000'|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n '000000000000000000000000'|| \n  MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n '0'|| \n '000000000'|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0000000000000000000'|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'||  '000000000000000000000000'|| \n  LPAD(MAX(CASE  WHEN CUST_OCCUPANT_CNIC IS NULL   THEN '             ' ELSE SUBSTR(CUST_OCCUPANT_CNIC, 1, 2) || '***' || SUBSTR(CUST_OCCUPANT_CNIC, 6, 1) || '****' || SUBSTR(CUST_OCCUPANT_CNIC, 11) END ),13,0) ||  MAX( NVL(CUST_OCCUPANT_CNIC_CODE,0))|| \n  MAX(case when UMRLL_PREMISSES_REF1 IS NOT NULL AND UMRLL_PREMISSES_REF2 IS NOT NULL AND UMRLL_PREMISSES_REF3 IS NOT NULL AND UMRLL_PREMISSES_REF4 IS NOT NULL AND UMRLL_PREMISSES_REF5 IS NOT NULL THEN 1 ELSE 9 END)|| \n MAX(nvl(case when MT_VOLTSPHASEWIRES in( 3,4,5,6) then 1 else 0 end,0))|| \n MAX(CASE WHEN UMRLL_PREMISSES_REF1 IS NOT NULL THEN 1 ELSE 0 END + CASE WHEN UMRLL_PREMISSES_REF2 IS NOT NULL THEN 1 ELSE 0 END + CASE WHEN UMRLL_PREMISSES_REF3 IS NOT NULL THEN 1 ELSE 0 END +CASE WHEN UMRLL_PREMISSES_REF4 IS NOT NULL THEN 1 ELSE 0 END + CASE  WHEN UMRLL_PREMISSES_REF5 IS NOT NULL THEN 1 ELSE 0 END)|| \n MAX(NVL(LPAD(UMRLL_PREMISSES_REF1,14,0),'00000000000000')) ||MAX(NVL(LPAD(UMRLL_PREMISSES_REF2,14,0),'00000000000000'))||MAX(NVL(LPAD(UMRLL_PREMISSES_REF3,14,0), '00000000000000'))||MAX(NVL(LPAD(UMRLL_PREMISSES_REF4,14,0), '00000000000000'))||MAX(NVL(LPAD(UMRLL_PREMISSES_REF5,14,0), '00000000000000'))|| \n '9'|| \nMAX( CASE WHEN UMRLL_PRORATE_SNAP_DATE IS NULL  \nOR TO_CHAR(UMRLL_PRORATE_SNAP_DATE,'YYYYMMDD') > TO_CHAR(SYSDATE,'YYYYMMDD') \n OR  TO_CHAR(UMRLL_PRORATE_SNAP_DATE,'YYYYMMDD') < TO_CHAR(sysdate-35,'YYYYMMDD') \n OR TO_CHAR(NVL(CUST_CNG_REF_MONTH,'01-JAN-1990'),'YYYYMM') = TO_CHAR(billcyc_month,'YYYYMM') \n THEN  TO_CHAR(SC.UBSD_MRDATE,'YYYYMMDD') \nELSE   NVL(TO_CHAR(UMRLL_PRORATE_SNAP_DATE,'YYYYMMDD'),'        ') END )||   MAX(CASE WHEN SD_CUST_ID_REF IS NULL THEN 'N' ELSE 'Y' END ) || LPAD(CUST_CONSUMERNO,10,0)|| \n LPAD(' ',67,' ') \n FROM TBL_MD_CUSTOMERS \n  LEFT OUTER JOIN TBL_SENSITIVE_DATA ON SD_CUST_ID_REF = CUST_ID \n LEFT OUTER JOIN TBL_MR_RECONCILE ON CUST_ID_REF=CUST_ID AND BILLCYC_ID_REF = " + int_billcyc_id + "\t\n" + " LEFT OUTER JOIN MR_K_TAB2 ON CUSTOMER_ID = CUST_ID  AND MR_K_TAB1_ID = " + this.m_int_recID + "\t\n" + " LEFT OUTER JOIN TBL_MRLATITUDE_LONGITUDE ON UMRLL_CUST_ID_REF = CUST_ID AND UMRLL_BILLCYC_ID_REF  = " + int_billcyc_id + "-1  \n" + " LEFT OUTER JOIN vu_billingschedule SC ON CUST_B_ID_reF = SC.UBSD_B_ID_REF AND SC.ubs_billcyc_id_ref = " + int_billcyc_id + "-1  \n" + " INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + " INNER JOIN TBL_MD_CUSTOMERACCOUNT ON CA_CUST_ID_REF = CUST_ID \n" + " INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CMD_CUST_ID_REF = CUST_ID AND METER_SEQ = CMD_SETNO AND CMD_METERSTATUS >= CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (-3,-2,2) THEN -2 ELSE 0 END     AND ( CMD_METER_ID >= CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (-2, 2) THEN (SELECT MAX(I.CMD_METER_ID) FROM TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 AND I.CMD_METERCATEGORY = 1 AND I.CMD_CUST_ID_REF = CUST_ID ) END \n" + "   OR   CMD_METER_ID = CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS NOT IN (-2, 2) THEN CMD_METER_ID  END \n" + "   ) \n" + " INNER JOIN TBL_MD_FEEDERS ON F_ID = CMD_F_ID_REF \n" + " INNER JOIN TBL_MD_METERTYPES ON MT_ID = CMD_MT_ID_REF \n" + " INNER JOIN TBL_MD_MANUFACTURERS ON MANUF_ID = MT_MANUF_ID_REF \n" + " INNER JOIN TBL_MD_METERLOCATIONS ON ML_ID = CMD_ML_ID_REF \n" + " INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = CA_BILLCYC_ID_REF+1 \n" + " INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF \n" + " LEFT OUTER JOIN TBL_MD_GOVTDEPTCODES ON GDC_ID = CUST_GDC_ID_REF \n" + " LEFT OUTER JOIN TBL_MD_STANDARDCLASSCODES ON SCC_ID = CUST_SCC_ID_REF \n" + " LEFT OUTER JOIN TBL_MD_CUSTOMERDEFAULTINFO ON CDI_CUST_ID_REF = CUST_ID \n" + "\tWHERE CUST_B_ID_REF = " + batch + "\t\n" + "\tAND OU_CODE = " + subdiv + "\t\n" + " AND CUST_CONNECTIONTYPE=1 \n" + " AND CMD_METERCATEGORY = 1 \n" + " AND NVL(CUST_ISAMR,0)  NOT IN ( 1,2) \n" + " GROUP BY TRIM(TO_CHAR(BILLCYC_MONTH,'YYYYMM')),CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO, \n" + " RPAD(SUBSTR(CUST_NAME,1,30),30,' '),RPAD(SUBSTR(NVL(CUST_RELATIONNAME,' '),1,30),30,' '),RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' '),RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' '), \n" + " LPAD(TRF_CODE,2,0),LPAD(NVL(TRIM(TO_CHAR(CUST_CNG_REF_MONTH,'YYYYMM')),'000000'),6,0),NVL(TRIM(REPLACE(CASE WHEN CUST_OLD_REFNO = 'null' THEN NULL ELSE CUST_OLD_REFNO END  ,'-','')),'00000000000000'),LPAD(NVL(TRIM(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD')),'00000000'),8,0), \n" + " LPAD(NVL(CUST_NOOFACS,0),2,0),NVL(CUST_SEASONALCODE,0),LPAD(NVL(CUST_SEASONANAGE,0),2,0),LPAD(NVL(GDC_CODE,0),5,0), \n" + " LPAD(NVL(SCC_CODE,0),4,0),LPAD(NVL(CUST_NOOFTVSETS,0),3,0),NVL(CUST_RURALURBAN,0),NVL(CUST_ELECTRICITYDUTY,0),NVL(CUST_INCOMETAXCODE,0),LPAD(NVL(CDI_DEFAULTISSUENO,0),14,0), \n" + " LPAD(NVL(TO_CHAR(CDI_DEFAULTISSUEDATE,'YYYYMMDD'),'00000000'),8,0),LPAD(NVL(TO_CHAR(CDI_DEFAULTEXECUTIONDATE ,'YYYYMMDD'),'00000000'),8,0),CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (0,1) THEN '0' WHEN TBL_MD_CUSTOMERS.CUST_STATUS = 3 THEN 'R' ELSE 'M' END, \n" + " NVL(CDI_DEFAULTLEVEL,0),LPAD(NVL(TO_CHAR(CDI_RECONNECTIONDATE ,'YYYYMMDD'),'00000000'),8,0) \n" + "\tORDER BY CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO\t\n";
            } else if (doc_type == 5) {
               System.out.println("Ind. (upto 500KW) starting here ............  ");
               System.out.println("Ind. (upto 500KW) starting here ............  ");
               System.out.println("Ind. (upto 500KW) starting here ............  ");
               str_data_qry = "\tSELECT \n 0|| \n TRIM(TO_CHAR(BILLCYC_MONTH,'YYYYMM'))|| \n LPAD(CUST_B_ID_REF,2,0)|| \n OU_CODE|| \n LPAD(CUST_B_ID_REF,2,0)|| \n LPAD(CUST_CONSUMERNO,7,0)|| \n RPAD(SUBSTR(CUST_NAME,1,30),30,' ')|| \n RPAD(SUBSTR(NVL(CUST_RELATIONNAME,' '),1,30),30,' ')|| \n RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' ')|| \n RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' ')|| \n LPAD(MAX(CASE  WHEN TRIM(FNC_GET_VALID_CELLNO(CUST_CELL, CUST_CELL1, CUST_CELL2, CUST_CELL3, CUST_CELL4)) IS NULL  THEN '            ' ELSE SUBSTR(TRIM(FNC_GET_VALID_CELLNO(CUST_CELL, CUST_CELL1, CUST_CELL2, CUST_CELL3, CUST_CELL4)), 1, 4) || '*****' || SUBSTR(TRIM(FNC_GET_VALID_CELLNO(CUST_CELL, CUST_CELL1, CUST_CELL2, CUST_CELL3, CUST_CELL4)), 10) END),12,0)|| \n LPAD(TRF_CODE,2,0)|| \n LPAD(NVL(TRIM(TO_CHAR(CUST_CNG_REF_MONTH,'YYYYMM')),'000000'),6,0)|| \n LPAD(NVL(TRIM(REPLACE(CASE WHEN CUST_OLD_REFNO = 'null' then null ELSE CUST_OLD_REFNO END  ,'-','')),'00000000000000'),14,'0')|| \n LPAD(NVL(TRIM(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD')),'00000000'),8,0)|| \n 0|| \n MAX(TRIM(TO_CHAR(CUST_LOAD,'00000.00')))|| \n LPAD(NVL(CUST_NOOFACS,0),2,0)|| \n NVL(CUST_SEASONALCODE,0)|| \n LPAD(NVL(CUST_SEASONANAGE,0),2,0)|| \n LPAD(NVL(GDC_CODE,0),5,0)|| \n LPAD(NVL(SCC_CODE,0),4,0)|| \n LPAD(NVL(CUST_NOOFTVSETS,0),3,0)|| \n NVL(CUST_RURALURBAN,0)|| \n NVL(CUST_ELECTRICITYDUTY,0)|| \n NVL(CUST_INCOMETAXCODE,0)|| \n MAX(NVL(CASE WHEN CMD_SETNO = 1 THEN ML_CODE END,' '))|| \n MAX(NVL(CMD_SETNO,1))|| \n '000'|| \n LPAD(NVL(CDI_DEFAULTISSUENO,0),14,0)|| \n LPAD(NVL(TO_CHAR(CDI_DEFAULTISSUEDATE,'YYYYMMDD'),'00000000'),8,0)|| \n LPAD(NVL(TO_CHAR(CDI_DEFAULTEXECUTIONDATE ,'YYYYMMDD'),'00000000'),8,0)|| \n CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (0,1) THEN '0' WHEN TBL_MD_CUSTOMERS.CUST_STATUS = 3 THEN 'R' ELSE 'M' END|| \n NVL(CDI_DEFAULTLEVEL,0)|| \n LPAD(NVL(TO_CHAR(CDI_RECONNECTIONDATE ,'YYYYMMDD'),'00000000'),8,0)|| \n MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0' || \n MAX(LPAD(nvl( (CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN  CORRES_MONTH_UNITS  ELSE 0 END) ,'000000000'),9,0)) || \n MAX( LPAD((CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN \n NVL( FNC_AVG( UNITS_KWH1_1, UNITS_KWH1_2,UNITS_KWH1_3,UNITS_KWH1_4,UNITS_KWH1_5,UNITS_KWH1_6, \n UNITS_KWH1_7,UNITS_KWH1_8,UNITS_KWH1_9,UNITS_KWH1_10,UNITS_KWH1_11, UNITS_KWH1_12),'000000000') ELSE 0 END),9,0)) || \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n\t '000000000000000000000000'|| \n  MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n '0'|| \n '000000000'|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0' || \n MAX(LPAD( nvl( (CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN  CORRES_MONTH_UNITS  ELSE 0 END),'000000000'),9,0)) || \n MAX( LPAD((CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN \n NVL( FNC_AVG( UNITS_KWH1_1, UNITS_KWH1_2,UNITS_KWH1_3,UNITS_KWH1_4,UNITS_KWH1_5,UNITS_KWH1_6, \n UNITS_KWH1_7,UNITS_KWH1_8,UNITS_KWH1_9,UNITS_KWH1_10,UNITS_KWH1_11, UNITS_KWH1_12),'000000000') ELSE 0 END),9,0)) || \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n '000000000000000000000000'|| \n  MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n '0'|| \n '000000000'|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0000000000000000000'|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n\t '000000000000000000000000'|| \n  MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n '0'|| \n '000000000'|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0000000000000000000'|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n '000000000000000000000000'|| \n LPAD(MAX(CASE  WHEN CUST_OCCUPANT_CNIC IS NULL   THEN '             ' ELSE SUBSTR(CUST_OCCUPANT_CNIC, 1, 2) || '***' || SUBSTR(CUST_OCCUPANT_CNIC, 6, 1) || '****' || SUBSTR(CUST_OCCUPANT_CNIC, 11) END ),13,0) ||  MAX( NVL(CUST_OCCUPANT_CNIC_CODE,0))|| \n MAX(case when UMRLL_PREMISSES_REF1 IS NOT NULL AND UMRLL_PREMISSES_REF2 IS NOT NULL AND UMRLL_PREMISSES_REF3 IS NOT NULL AND UMRLL_PREMISSES_REF4 IS NOT NULL AND UMRLL_PREMISSES_REF5 IS NOT NULL THEN 1 ELSE 9 END)|| \n MAX(nvl(case when MT_VOLTSPHASEWIRES in( 3,4,5,6) then 1 else 0 end,0))|| \n MAX(CASE WHEN UMRLL_PREMISSES_REF1 IS NOT NULL THEN 1 ELSE 0 END + CASE WHEN UMRLL_PREMISSES_REF2 IS NOT NULL THEN 1 ELSE 0 END + CASE WHEN UMRLL_PREMISSES_REF3 IS NOT NULL THEN 1 ELSE 0 END +CASE WHEN UMRLL_PREMISSES_REF4 IS NOT NULL THEN 1 ELSE 0 END + CASE  WHEN UMRLL_PREMISSES_REF5 IS NOT NULL THEN 1 ELSE 0 END)|| \n MAX(NVL(LPAD(UMRLL_PREMISSES_REF1,14,0),'00000000000000')) ||MAX(NVL(LPAD(UMRLL_PREMISSES_REF2,14,0),'00000000000000'))||MAX(NVL(LPAD(UMRLL_PREMISSES_REF3,14,0), '00000000000000'))||MAX(NVL(LPAD(UMRLL_PREMISSES_REF4,14,0), '00000000000000'))||MAX(NVL(LPAD(UMRLL_PREMISSES_REF5,14,0), '00000000000000'))|| \n '9'|| \nMAX( CASE WHEN UMRLL_PRORATE_SNAP_DATE IS NULL  \nOR TO_CHAR(UMRLL_PRORATE_SNAP_DATE,'YYYYMMDD') > TO_CHAR(SYSDATE,'YYYYMMDD') \n OR  TO_CHAR(UMRLL_PRORATE_SNAP_DATE,'YYYYMMDD') < TO_CHAR(sysdate-35,'YYYYMMDD') \n OR TO_CHAR(NVL(CUST_CNG_REF_MONTH,'01-JAN-1990'),'YYYYMM') = TO_CHAR(billcyc_month,'YYYYMM') \n THEN  TO_CHAR(SC.UBSD_MRDATE,'YYYYMMDD') \nELSE   NVL(TO_CHAR(UMRLL_PRORATE_SNAP_DATE,'YYYYMMDD'),'        ') END )|| \n  MAX(CASE WHEN SD_CUST_ID_REF IS NULL THEN 'N' ELSE 'Y' END ) || LPAD(CUST_CONSUMERNO,10,0)|| \n LPAD(' ',67,' ') \n FROM TBL_MD_CUSTOMERS \n LEFT OUTER JOIN TBL_SENSITIVE_DATA ON SD_CUST_ID_REF = CUST_ID \n LEFT OUTER JOIN TBL_MR_RECONCILE ON CUST_ID_REF=CUST_ID AND BILLCYC_ID_REF = " + int_billcyc_id + "\t\n" + " LEFT OUTER JOIN TBL_MRLATITUDE_LONGITUDE ON UMRLL_CUST_ID_REF = CUST_ID AND UMRLL_BILLCYC_ID_REF  = " + int_billcyc_id + "-1  \n" + " LEFT OUTER JOIN vu_billingschedule SC ON CUST_B_ID_reF = SC.UBSD_B_ID_REF AND SC.ubs_billcyc_id_ref  = " + int_billcyc_id + "-1  \n" + " INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + " INNER JOIN TBL_MD_CUSTOMERACCOUNT ON CA_CUST_ID_REF = CUST_ID \n" + " INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CMD_CUST_ID_REF = CUST_ID \n" + " AND CMD_METERSTATUS >= CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (-3,-2,2) THEN -2 ELSE 0 END \n" + " AND ( CMD_METER_ID >= CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (-2, 2) THEN (SELECT MAX(I.CMD_METER_ID) FROM TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 AND I.CMD_METERCATEGORY = 1 AND I.CMD_CUST_ID_REF = CUST_ID ) END \n" + "  OR   CMD_METER_ID = CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS NOT IN (-2, 2) THEN CMD_METER_ID  END \n" + "  ) \n" + " LEFT OUTER JOIN MR_MDI_K_TAB4 ON CUSTOMER_ID = CUST_ID  AND MR_K_TAB1_ID = " + this.m_int_recID + "\t AND CMD_SETNO = METER_SEQ AND CMD_METERCATEGORY = CASE WHEN METER_CAT*1 = 0 THEN 3 ELSE METER_CAT*1 END  \n" + " INNER JOIN TBL_MD_FEEDERS ON F_ID = CMD_F_ID_REF \n" + " INNER JOIN TBL_MD_METERTYPES ON MT_ID = CMD_MT_ID_REF \n" + " INNER JOIN TBL_MD_MANUFACTURERS ON MANUF_ID = MT_MANUF_ID_REF \n" + " INNER JOIN TBL_MD_METERLOCATIONS ON ML_ID = CMD_ML_ID_REF \n" + " INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = CA_BILLCYC_ID_REF+1 \n" + " INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF \n" + " LEFT OUTER JOIN TBL_MD_GOVTDEPTCODES ON GDC_ID = CUST_GDC_ID_REF \n" + " LEFT OUTER JOIN TBL_MD_STANDARDCLASSCODES ON SCC_ID = CUST_SCC_ID_REF \n" + " LEFT OUTER JOIN TBL_MD_CUSTOMERDEFAULTINFO ON CDI_CUST_ID_REF = CUST_ID \n" + "\tWHERE CUST_B_ID_REF = " + batch + "\t\n" + "\tAND OU_CODE = " + subdiv + "\t\n" + " AND CUST_CONNECTIONTYPE=2 \n" + " AND NVL(CUST_ISAMR,0)  NOT IN ( 1,2) \n" + " GROUP BY TRIM(TO_CHAR(BILLCYC_MONTH,'YYYYMM')),CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO, \n" + " RPAD(SUBSTR(CUST_NAME,1,30),30,' '),RPAD(SUBSTR(NVL(CUST_RELATIONNAME,' '),1,30),30,' '),RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' '),RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' '), \n" + " LPAD(TRF_CODE,2,0),LPAD(NVL(TRIM(TO_CHAR(CUST_CNG_REF_MONTH,'YYYYMM')),'000000'),6,0),LPAD(NVL(TRIM(REPLACE(CASE WHEN CUST_OLD_REFNO = 'null' then null ELSE CUST_OLD_REFNO END  ,'-','')),'00000000000000'),14,'0'), \n" + " LPAD(NVL(TRIM(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD')),'00000000'),8,0), \n" + " LPAD(NVL(CUST_NOOFACS,0),2,0),NVL(CUST_SEASONALCODE,0),LPAD(NVL(CUST_SEASONANAGE,0),2,0), \n" + " LPAD(NVL(GDC_CODE,0),5,0), \n" + " LPAD(NVL(SCC_CODE,0),4,0),LPAD(NVL(CUST_NOOFTVSETS,0),3,0),NVL(CUST_RURALURBAN,0),NVL(CUST_ELECTRICITYDUTY,0), \n" + " NVL(CUST_INCOMETAXCODE,0),LPAD(NVL(CDI_DEFAULTISSUENO,0),14,0), \n" + " LPAD(NVL(TO_CHAR(CDI_DEFAULTISSUEDATE,'YYYYMMDD'),'00000000'),8,0), \n" + " LPAD(NVL(TO_CHAR(CDI_DEFAULTEXECUTIONDATE ,'YYYYMMDD'),'00000000'),8,0), \n" + " CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (0,1) THEN '0' WHEN TBL_MD_CUSTOMERS.CUST_STATUS = 3 THEN 'R' ELSE 'M' END, \n" + " NVL(CDI_DEFAULTLEVEL,0),LPAD(NVL(TO_CHAR(CDI_RECONNECTIONDATE ,'YYYYMMDD'),'00000000'),8,0) \n" + " ORDER BY CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO  \n";
            } else if (doc_type == 6) {
               System.out.println("Ind. (over 500KW)  stating here .............  ");
               System.out.println("Ind. (over 500KW)  stating here ............  ");
               System.out.println("Ind. (over 500KW)  stating here ............  ");
               str_data_qry = " SELECT \n 0|| \n TRIM(TO_CHAR(BILLCYC_MONTH,'YYYYMM'))|| \n LPAD(CUST_B_ID_REF,2,0)|| \n OU_CODE|| \n LPAD(CUST_B_ID_REF,2,0)|| \n LPAD(CUST_CONSUMERNO,7,0)|| \n RPAD(SUBSTR(CUST_NAME,1,30),30,' ')|| \n RPAD(SUBSTR(NVL(CUST_RELATIONNAME,' '),1,30),30,' ')|| \n RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' ')|| \n RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' ')|| \n LPAD(MAX(CASE  WHEN TRIM(FNC_GET_VALID_CELLNO(CUST_CELL, CUST_CELL1, CUST_CELL2, CUST_CELL3, CUST_CELL4)) IS NULL  THEN '            ' ELSE SUBSTR(TRIM(FNC_GET_VALID_CELLNO(CUST_CELL, CUST_CELL1, CUST_CELL2, CUST_CELL3, CUST_CELL4)), 1, 4) || '*****' || SUBSTR(TRIM(FNC_GET_VALID_CELLNO(CUST_CELL, CUST_CELL1, CUST_CELL2, CUST_CELL3, CUST_CELL4)), 10) END),12,0)|| \n LPAD(TRF_CODE,2,0)|| \n LPAD(NVL(TRIM(TO_CHAR(CUST_CNG_REF_MONTH,'YYYYMM')),'000000'),6,0)|| \n LPAD(NVL(TRIM(REPLACE(CASE WHEN CUST_OLD_REFNO = 'null' THEN NULL ELSE CUST_OLD_REFNO END   ,'-','')),'00000000000000'),14,'0')|| \n LPAD(NVL(TRIM(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD')),'00000000'),8,0)|| \n 0|| \n MAX(TRIM(TO_CHAR(CUST_LOAD,'00000.00')))|| \n LPAD(NVL(CUST_NOOFACS,0),2,0)|| \n NVL(CUST_SEASONALCODE,0)|| \n LPAD(NVL(CUST_SEASONANAGE,0),2,0)|| \n LPAD(NVL(GDC_CODE,0),5,0)|| \n LPAD(NVL(SCC_CODE,0),4,0)|| \n LPAD(NVL(CUST_NOOFTVSETS,0),3,0)|| \n NVL(CUST_RURALURBAN,0)|| \n NVL(CUST_ELECTRICITYDUTY,0)|| \n NVL(CUST_INCOMETAXCODE,0)|| \n MAX(NVL(CASE WHEN CMD_SETNO = 1 THEN ML_CODE END,' '))|| \n MAX(NVL(CMD_SETNO,1))|| \n '000'|| \n LPAD(NVL(CDI_DEFAULTISSUENO,0),14,0)|| \n LPAD(NVL(TO_CHAR(CDI_DEFAULTISSUEDATE,'YYYYMMDD'),'00000000'),8,0)|| \n LPAD(NVL(TO_CHAR(CDI_DEFAULTEXECUTIONDATE ,'YYYYMMDD'),'00000000'),8,0)|| \n CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (0,1) THEN '0' WHEN TBL_MD_CUSTOMERS.CUST_STATUS = 3 THEN 'R' ELSE 'M' END|| \n NVL(CDI_DEFAULTLEVEL,0)|| \n LPAD(NVL(TO_CHAR(CDI_RECONNECTIONDATE ,'YYYYMMDD'),'00000000'),8,0)|| \n MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0' || \n MAX(LPAD(nvl( (CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN  CORRES_MONTH_UNITS  ELSE 0 END) ,'000000000'),9,0)) || \n MAX( LPAD((CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 1 THEN \n   NVL( FNC_AVG( UNITS_KWH1_1, UNITS_KWH1_2,UNITS_KWH1_3,UNITS_KWH1_4,UNITS_KWH1_5,UNITS_KWH1_6, \n   UNITS_KWH1_7,UNITS_KWH1_8,UNITS_KWH1_9,UNITS_KWH1_10,UNITS_KWH1_11, UNITS_KWH1_12),'000000000') ELSE 0 END),9,0)) || \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 1  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n\t '000000000000000000000000'|| \n  MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n '0'|| \n '000000000'|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0' || \n MAX(LPAD( nvl( (CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN  CORRES_MONTH_UNITS  ELSE 0 END),'000000000'),9,0)) || \n MAX( LPAD((CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 1 THEN \n   NVL( FNC_AVG( UNITS_KWH1_1, UNITS_KWH1_2,UNITS_KWH1_3,UNITS_KWH1_4,UNITS_KWH1_5,UNITS_KWH1_6, \n   UNITS_KWH1_7,UNITS_KWH1_8,UNITS_KWH1_9,UNITS_KWH1_10,UNITS_KWH1_11, UNITS_KWH1_12),'000000000') ELSE 0 END),9,0)) || \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 2  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n '000000000000000000000000'|| \n  MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n '0'|| \n '000000000'|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0000000000000000000'|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 3  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '0000000000000000000'|| \n\t '000000000000000000000000'|| \n  MAX(LPAD(F_CODE,6,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| \n '00000.0000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000.0000')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN CMD_RESETNO ELSE 0 END,3,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n '0'|| \n '000000000'|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n '000000000'|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| \n '0000000000000000000'|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2  THEN CASE WHEN CMD_METERSTATUS<0 THEN 'D' ELSE ''||CMD_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN CMD_METERNUMBER ELSE '' END,' '),10,' '))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| \n MAX(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN CMD_KVARHCODE ELSE 0 END,1,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| \n MAX(LPAD(CASE WHEN CMD_SETNO = 4  AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| \n\t '0000000000000000000'|| \n\t '000000000000000000000000'|| \n  LPAD(MAX(CASE  WHEN CUST_OCCUPANT_CNIC IS NULL   THEN '             ' ELSE SUBSTR(CUST_OCCUPANT_CNIC, 1, 2) || '***' || SUBSTR(CUST_OCCUPANT_CNIC, 6, 1) || '****' || SUBSTR(CUST_OCCUPANT_CNIC, 11) END ),13,0) ||  MAX( NVL(CUST_OCCUPANT_CNIC_CODE,0))|| \n MAX(case when UMRLL_PREMISSES_REF1 IS NOT NULL AND UMRLL_PREMISSES_REF2 IS NOT NULL AND UMRLL_PREMISSES_REF3 IS NOT NULL AND UMRLL_PREMISSES_REF4 IS NOT NULL AND UMRLL_PREMISSES_REF5 IS NOT NULL THEN 1 ELSE 9 END)|| \n MAX(nvl(case when MT_VOLTSPHASEWIRES in( 3,4,5,6) then 1 else 0 end,0))|| \n MAX(CASE WHEN UMRLL_PREMISSES_REF1 IS NOT NULL THEN 1 ELSE 0 END + CASE WHEN UMRLL_PREMISSES_REF2 IS NOT NULL THEN 1 ELSE 0 END + CASE WHEN UMRLL_PREMISSES_REF3 IS NOT NULL THEN 1 ELSE 0 END +CASE WHEN UMRLL_PREMISSES_REF4 IS NOT NULL THEN 1 ELSE 0 END + CASE  WHEN UMRLL_PREMISSES_REF5 IS NOT NULL THEN 1 ELSE 0 END)|| \n MAX(NVL(LPAD(UMRLL_PREMISSES_REF1,14,0),'00000000000000')) ||MAX(NVL(LPAD(UMRLL_PREMISSES_REF2,14,0),'00000000000000'))||MAX(NVL(LPAD(UMRLL_PREMISSES_REF3,14,0), '00000000000000'))||MAX(NVL(LPAD(UMRLL_PREMISSES_REF4,14,0), '00000000000000'))||MAX(NVL(LPAD(UMRLL_PREMISSES_REF5,14,0), '00000000000000'))|| \n '9'|| \nMAX( CASE WHEN UMRLL_PRORATE_SNAP_DATE IS NULL  \nOR TO_CHAR(UMRLL_PRORATE_SNAP_DATE,'YYYYMMDD') > TO_CHAR(SYSDATE,'YYYYMMDD') \n OR  TO_CHAR(UMRLL_PRORATE_SNAP_DATE,'YYYYMMDD') < TO_CHAR(sysdate-35,'YYYYMMDD') \n OR TO_CHAR(NVL(CUST_CNG_REF_MONTH,'01-JAN-1990'),'YYYYMM') = TO_CHAR(billcyc_month,'YYYYMM') \n THEN  TO_CHAR(SC.UBSD_MRDATE,'YYYYMMDD') \nELSE   NVL(TO_CHAR(UMRLL_PRORATE_SNAP_DATE,'YYYYMMDD'),'        ') END )|| \n  MAX(CASE WHEN SD_CUST_ID_REF IS NULL THEN 'N' ELSE 'Y' END ) || LPAD(CUST_CONSUMERNO,10,0)|| \n\t LPAD(' ',67,' ') \n FROM TBL_MD_CUSTOMERS \n LEFT OUTER JOIN TBL_SENSITIVE_DATA ON SD_CUST_ID_REF = CUST_ID \n LEFT OUTER JOIN TBL_MR_RECONCILE ON CUST_ID_REF=CUST_ID AND BILLCYC_ID_REF = " + int_billcyc_id + "\t\n" + " LEFT OUTER JOIN MR_MDI_K_TAB4 ON CUSTOMER_ID = CUST_ID  AND MR_K_TAB1_ID = " + this.m_int_recID + "\t\n" + " LEFT OUTER JOIN TBL_MRLATITUDE_LONGITUDE ON UMRLL_CUST_ID_REF = CUST_ID AND UMRLL_BILLCYC_ID_REF  = " + int_billcyc_id + "-1  \n" + "  LEFT OUTER JOIN vu_billingschedule SC ON CUST_B_ID_reF = SC.UBSD_B_ID_REF AND SC.ubs_billcyc_id_ref = " + int_billcyc_id + "-1  \n" + " INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + " INNER JOIN TBL_MD_CUSTOMERACCOUNT ON CA_CUST_ID_REF = CUST_ID \n" + " INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CMD_CUST_ID_REF = CUST_ID   AND CMD_SETNO = METER_SEQ AND CMD_METERCATEGORY = CASE WHEN METER_CAT*1 = 0 THEN 3 ELSE METER_CAT*1 END \n" + "  AND CMD_METERSTATUS >= CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (-3,-2,2) THEN -2 ELSE 0 END \n" + "  AND ( CMD_METER_ID >= CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (-2, 2) THEN (SELECT MAX(I.CMD_METER_ID) FROM TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 AND I.CMD_METERCATEGORY = 1 AND I.CMD_CUST_ID_REF = CUST_ID ) END \n" + "        OR   CMD_METER_ID = CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS NOT IN (-2, 2) THEN CMD_METER_ID  END \n" + "        ) \n" + " INNER JOIN TBL_MD_FEEDERS ON F_ID = CMD_F_ID_REF \n" + " INNER JOIN TBL_MD_METERTYPES ON MT_ID = CMD_MT_ID_REF \n" + " INNER JOIN TBL_MD_MANUFACTURERS ON MANUF_ID = MT_MANUF_ID_REF \n" + " INNER JOIN TBL_MD_METERLOCATIONS ON ML_ID = CMD_ML_ID_REF \n" + " INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = CA_BILLCYC_ID_REF+1 \n" + " INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF \n" + " LEFT OUTER JOIN TBL_MD_GOVTDEPTCODES ON GDC_ID = CUST_GDC_ID_REF \n" + " LEFT OUTER JOIN TBL_MD_STANDARDCLASSCODES ON SCC_ID = CUST_SCC_ID_REF \n" + " LEFT OUTER JOIN TBL_MD_CUSTOMERDEFAULTINFO ON CDI_CUST_ID_REF = CUST_ID \n" + " WHERE CUST_B_ID_REF = " + batch + "\t\n" + " AND OU_CODE = " + subdiv + "\t\n" + " AND CUST_CONNECTIONTYPE=3 \n" + " AND NVL(CUST_ISAMR,0)  NOT IN ( 1,2) \n" + " GROUP BY TRIM(TO_CHAR(BILLCYC_MONTH,'YYYYMM')),CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO, \n" + " RPAD(SUBSTR(CUST_NAME,1,30),30,' '),RPAD(SUBSTR(NVL(CUST_RELATIONNAME,' '),1,30),30,' '), \n" + " RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' '),RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' '), \n" + " LPAD(TRF_CODE,2,0),LPAD(NVL(TRIM(TO_CHAR(CUST_CNG_REF_MONTH,'YYYYMM')),'000000'),6,0), \n" + " LPAD(NVL(TRIM(REPLACE(CASE WHEN CUST_OLD_REFNO = 'null' THEN NULL ELSE CUST_OLD_REFNO END   ,'-','')),'00000000000000'),14,'0'), \n" + " LPAD(NVL(TRIM(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD')),'00000000'),8,0), \n" + " LPAD(NVL(CUST_NOOFACS,0),2,0),NVL(CUST_SEASONALCODE,0),LPAD(NVL(CUST_SEASONANAGE,0),2,0), \n" + " LPAD(NVL(GDC_CODE,0),5,0), \n" + " LPAD(NVL(SCC_CODE,0),4,0),LPAD(NVL(CUST_NOOFTVSETS,0),3,0),NVL(CUST_RURALURBAN,0), \n" + " NVL(CUST_ELECTRICITYDUTY,0),NVL(CUST_INCOMETAXCODE,0),LPAD(NVL(CDI_DEFAULTISSUENO,0),14,0), \n" + " LPAD(NVL(TO_CHAR(CDI_DEFAULTISSUEDATE,'YYYYMMDD'),'00000000'),8,0), \n" + " LPAD(NVL(TO_CHAR(CDI_DEFAULTEXECUTIONDATE ,'YYYYMMDD'),'00000000'),8,0), \n" + " CASE WHEN TBL_MD_CUSTOMERS.CUST_STATUS IN (0,1) THEN '0' WHEN TBL_MD_CUSTOMERS.CUST_STATUS = 3 THEN 'R' ELSE 'M' END, \n" + " NVL(CDI_DEFAULTLEVEL,0),LPAD(NVL(TO_CHAR(CDI_RECONNECTIONDATE ,'YYYYMMDD'),'00000000'),8,0) \n" + " ORDER BY CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO \n";
            }

            System.out.println("qry: \n" + str_data_qry);
            if (batch == 0 || subdiv == 0) {
               return "RtnError: Give  Batch and Subdivision.";
            }

            String str_batch = Integer.toString(batch);
            System.out.println("str_batch:" + str_batch);
            if (str_batch.length() == 1) {
               str_batch = '0' + str_batch;
            }

            if (true) { // iDempiere: was the folder chooser
               this.file = CmWebFile.newFile("HHUMF-" + subdiv + "-B" + str_batch + "-M" + year + (String.valueOf(month).length() == 1 ? "0" : "") + month + ".DAT"); // iDempiere: browser download
               System.out.println("getSelectedFile() : " + this.file);
               this.path = this.file.getPath();
               System.out.println("path is " + this.path);
            } else {
               System.out.println("No Selection ");
            }

            if (this.path.equals("")) {
               System.out.println("Error------> Path is missing from the selection");
               this.massage = this.massage + "Path is missing from the selection";
               return this.massage;
            }

            String str_query = "SELECT REC||LPAD(COUNTER,7,0) HEADER \n FROM ( \n SELECT MAX('H'||SUBSTR(OU_CODE,1,4)||LPAD(DOCE_B_ID_REF,2,0)||TRIM(TO_CHAR(BILLCYC_MONTH,'YYYYMM'))) REC,COUNT(*) COUNTER FROM TBL_DOC_INDEX \n INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID=DOC_BILLCYC_ID_REF \n INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID  \n INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF \n WHERE DOC_ID = " + docid + " )";
            this.m_userDoc.prt_vid_setQuery(str_query);
            String str_header = "";
            str_header = this.m_userDoc.pbl_bln_executeQuery(1) + "000                                                                                                                        000000000000000000000000000000000000000000 00000.0000000000000000000 00 0000000000000000000000000000000000 000000000000000           000000000000000.00000000.000000000.000000000.00000000000000000000 000000000           000000000000000.0000000000000.00000000000.00000000000000000000000.00 000000000000000000           0000000000000000.00000000000.00000000000.0000000000000000 000000000000000000000000000000000000000           000000000000000.00000000.000000000.000000000.00000000000000000000 000000000           000000000000000.0000000000000.00000000000.00000000000000000000000.00 000000000000000000           0000000000000000.00000000000.00000000000.0000000000000000 000000000000000000000000000000000000000           000000000000000.00000000.000000000.000000000.00000000000000000000 000000000           000000000000000.0000000000000.00000000000.00000000000000000000000.00 000000000000000000           0000000000000000.00000000000.00000000000.0000000000000000 000000000000000000000000000000000000000           000000000000000.00000000.000000000.000000000.00000000000000000000 000000000           000000000000000.0000000000000.00000000000.00000000000000000000000.00 000000000000000000           0000000000000000.00000000000.00000000000.0000000000000000 00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000                                                                   ";
            System.out.println("qry:" + str_data_qry);
            FileWriter fw = new FileWriter(this.path);
            PrintWriter pw = new PrintWriter(fw);
            pw.print(str_header + CmWebFile.EOL);
            System.out.println(" header:  " + str_header);
            if (!this.m_userDoc.pbl_bln_addNewTable("ReportData", str_data_qry)) {
               System.out.println("No Rows Available in the table");
               this.massage = this.massage + "No Rows Available in the table";
            } else {
               while(this.m_userDoc.pbl_bln_isNextRowAvailable("ReportData")) {
                  pw.print(this.m_userDoc.pbl_str_getData("ReportData", 1).toString() + CmWebFile.EOL);
               }

               System.out.println("File writed completely");
            }

            pw.flush();
            fw.close();
            pw.close();
            CmWebFile.download(this.file); // iDempiere: browser download
            this.massage = this.massage + "File Generated Successfully";
         } else if (this.m_int_pid == 1001871) {
            System.out.println("*************************************************");
            System.out.println("*     \tGenerating DAT File\t\t\t        \t*");
            System.out.println("*************************************************");
            String str = " select DOC_ID,BATCHNO,SUBDIV from MR_K_TAB1 where MR_K_TAB1_ID = " + this.m_int_recID;
            int batch = 0;
            int subdiv = 0;
            int billcyc = 0;
            int docid = 0;
            int doc_type = 0;
            int month = 0;
            int year = 0;
            this.m_userDoc.prt_vid_setQuery(str);

            try {
               docid = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
               batch = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
               subdiv = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
            } catch (Exception e) {
               e.printStackTrace();
            }

            System.out.println("doc_id =" + Integer.toString(docid) + " batch=" + Integer.toString(batch) + " subdiv=" + Integer.toString(subdiv));
            String query = " select NVL(doc_doct_id_ref,0) ,  to_char(billcyc_month , 'mm')  , to_char(billcyc_month , 'yyyy') \n from tbl_doc_index  inner join tbl_md_billingcycles on doc_billcyc_id_ref = billcyc_id \t\n where doc_docs_id_ref = 17 and doc_id =" + docid;

            try {
               this.m_userDoc.prt_vid_setQuery(query);
               doc_type = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
               month = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
               year = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
               System.out.println("doc_t:" + doc_type);
            } catch (Exception e) {
               e.printStackTrace();
            }

            System.out.println("Documnet type is -=====  " + doc_type);
            System.out.println("billing Month is -=====  " + month);
            System.out.println("billing year is -=====  " + year);
            if (doc_type == 0) {
               this.massage = "RtnError: Export Failure MR Is Not In Pre-Enter Generated State .. ";
               return this.massage;
            }

            if (doc_type != 4 && doc_type != 5 && doc_type != 6) {
               this.massage = "RtnError: Export Failure Doc is not of type Genral, Industrial (under 500kwh) or (Above 500kwh)";
               return this.massage;
            }

            String str_data_qry = "";
            if (doc_type == 4) {
               str_data_qry = " SELECT \nLPAD(CUST_B_ID_REF,2,0)||OU_CODE||LPAD(CUST_CONSUMERNO,7,0) ||','||\nMAX(REPLACE(NVL(LPAD(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN TO_CHAR(CMD_METERNUMBER) ELSE '' END,10,' '),'          '),',',' ')) ||','||\nMAX(LPAD(TRF_CODE,2,0)) ||','||\nMAX(LPAD(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN F_CODE ELSE 0 END,6,0)) ||','|| \nMAX(OU_CODE) ||','||\nMAX(TRIM(TO_CHAR(CUST_LOAD,'00000.00'))) ||','||\nMAX(REPLACE(RPAD(SUBSTR(CUST_NAME,1,30),30,' '),',','-')) ||','||\nMAX(REPLACE(RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' '),',','-')) ||','||\nMAX(REPLACE(RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' '),',','-')) ||','||\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','||\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \n\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','||\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \n\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000'))) ||','||" + month + "||','||" + year + " \n" + "\n" + "FROM lescoprod.TBL_MD_CUSTOMERS \n" + "INNER JOIN lescoprod.TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + "INNER JOIN lescoprod.TBL_MD_CUSTOMERMETERDETAILS ON CMD_CUST_ID_REF = CUST_ID AND CMD_METERSTATUS >= CASE WHEN CUST_STATUS IN (-3,-2,2) THEN -2 ELSE 0 END AND CMD_METER_ID = CASE WHEN \n" + "CUST_STATUS <> 2 THEN CMD_METER_ID ELSE  (SELECT MAX(I.CMD_METER_ID) FROM lescoprod.TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 AND I.CMD_METERCATEGORY = 1 AND I.CMD_CUST_ID_REF = \n" + "CUST_ID ) END   \n" + "INNER JOIN lescoprod.TBL_MD_FEEDERS ON F_ID = CMD_F_ID_REF \n" + "INNER JOIN lescoprod.TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF \n" + "WHERE CUST_B_ID_REF = " + batch + " \n" + " AND OU_CODE = " + subdiv + " \n" + "GROUP BY CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO\n" + "ORDER BY CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO ";
            } else if (doc_type == 5) {
               str_data_qry = " SELECT \nLPAD(CUST_B_ID_REF,2,0)||OU_CODE||LPAD(CUST_CONSUMERNO,7,0) ||','||\nMAX(REPLACE(NVL(LPAD(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN TO_CHAR(CMD_METERNUMBER) ELSE '' END,10,' '),'          '),',',' ')) ||','||\nMAX(LPAD(TRF_CODE,2,0)) ||','||\nMAX(LPAD(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN F_CODE ELSE 0 END,6,0)) ||','|| \nMAX(OU_CODE) ||','||\nMAX(TRIM(TO_CHAR(CUST_LOAD,'00000.00'))) ||','||\nMAX(REPLACE(RPAD(SUBSTR(CUST_NAME,1,30),30,' '),',','-')) ||','||\nMAX(REPLACE(RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' '),',','-')) ||','||\nMAX(REPLACE(RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' '),',','-')) ||','||\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','||\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \n\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','||\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \n\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000'))) ||','||" + month + "||','||" + year + " \n" + "\n" + "FROM lescoprod.TBL_MD_CUSTOMERS \n" + "INNER JOIN lescoprod.TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + "INNER JOIN lescoprod.TBL_MD_CUSTOMERMETERDETAILS ON CMD_CUST_ID_REF = CUST_ID AND CMD_METERSTATUS >= CASE WHEN CUST_STATUS IN (-3,-2,2) THEN -2 ELSE 0 END AND CMD_METER_ID = CASE WHEN \n" + "CUST_STATUS <> 2 THEN CMD_METER_ID ELSE  (SELECT MAX(I.CMD_METER_ID) FROM lescoprod.TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 AND I.CMD_METERCATEGORY = 1 AND I.CMD_CUST_ID_REF = \n" + "CUST_ID ) END   \n" + "INNER JOIN lescoprod.TBL_MD_FEEDERS ON F_ID = CMD_F_ID_REF \n" + "INNER JOIN lescoprod.TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF \n" + "WHERE CUST_B_ID_REF = " + batch + " \n" + " AND OU_CODE = " + subdiv + " \n" + " AND CUST_CONNECTIONTYPE=2 \n" + "GROUP BY CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO\n" + "ORDER BY CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO ";
            } else if (doc_type == 6) {
               str_data_qry = " SELECT \nLPAD(CUST_B_ID_REF,2,0)||OU_CODE||LPAD(CUST_CONSUMERNO,7,0) ||','||\nMAX(REPLACE(NVL(LPAD(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN TO_CHAR(CMD_METERNUMBER) ELSE '' END,10,' '),'          '),',',' ')) ||','||\nMAX(LPAD(TRF_CODE,2,0)) ||','||\nMAX(LPAD(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN F_CODE ELSE 0 END,6,0)) ||','|| \nMAX(OU_CODE) ||','||\nMAX(TRIM(TO_CHAR(CUST_LOAD,'00000.00'))) ||','||\nMAX(REPLACE(RPAD(SUBSTR(CUST_NAME,1,30),30,' '),',','-')) ||','||\nMAX(REPLACE(RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' '),',','-')) ||','||\nMAX(REPLACE(RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' '),',','-')) ||','||\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','||\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \n\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','||\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00'))) ||','|| \n\nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000'))) ||','|| \nMAX(TRIM(TO_CHAR(CASE WHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000'))) ||','||" + month + "||','||" + year + " \n" + "\n" + "FROM lescoprod.TBL_MD_CUSTOMERS \n" + "INNER JOIN lescoprod.TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + "INNER JOIN lescoprod.TBL_MD_CUSTOMERMETERDETAILS ON CMD_CUST_ID_REF = CUST_ID AND CMD_METERSTATUS >= CASE WHEN CUST_STATUS IN (-3,-2,2) THEN -2 ELSE 0 END AND CMD_METER_ID = CASE WHEN \n" + "CUST_STATUS <> 2 THEN CMD_METER_ID ELSE  (SELECT MAX(I.CMD_METER_ID) FROM lescoprod.TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 AND I.CMD_METERCATEGORY = 1 AND I.CMD_CUST_ID_REF = \n" + "CUST_ID ) END   \n" + "INNER JOIN lescoprod.TBL_MD_FEEDERS ON F_ID = CMD_F_ID_REF \n" + "INNER JOIN lescoprod.TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF \n" + "WHERE CUST_B_ID_REF = " + batch + " \n" + " AND OU_CODE = " + subdiv + " \n" + " AND CUST_CONNECTIONTYPE = 3 \n" + "GROUP BY CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO\n" + "ORDER BY CUST_B_ID_REF,OU_CODE,CUST_CONSUMERNO ";
            }

            System.out.println("qry: \n" + str_data_qry);
            if (batch == 0 || subdiv == 0) {
               return "RtnError: Give  Batch and Subdivision.";
            }

            String str_batch = Integer.toString(batch);
            System.out.println("str_batch:" + str_batch);
            if (str_batch.length() == 1) {
               str_batch = '0' + str_batch;
            }

            if (true) { // iDempiere: was the folder chooser
               this.file = CmWebFile.newFile("BATCH_" + str_batch + "_SUBDIV_" + subdiv + "_MR_FILE.Dat"); // iDempiere: browser download
               System.out.println("getSelectedFile() : " + this.file);
               this.path = this.file.getPath();
               System.out.println("path is " + this.path);
            } else {
               System.out.println("No Selection ");
            }

            if (this.path.equals("")) {
               System.out.println("Error------> Path is missing from the selection");
               this.massage = this.massage + "Path is missing from the selection";
               return this.massage;
            }

            String str_header = "ReferenceNo,MeterNo,TariffCode,FeederCode,SubDivision,SanctionedLoad,ConsumerName,ConsumerAddress1,ConsumerAddress2,KWHReading1,KWHReading2,KWHReading3,KVARHReading1,KVARHReading2,KVARHReading,CumMDIReading1,CumMDIReading2,CumMDIReading3,BillingMonth,BillingYear";
            System.out.println("qry:" + str_data_qry);
            FileWriter fw = new FileWriter(this.path);
            PrintWriter pw = new PrintWriter(fw);
            pw.print(str_header + CmWebFile.EOL);
            System.out.println("header: " + str_header);
            if (!this.m_userDoc.pbl_bln_addNewTable("ReportData", str_data_qry)) {
               System.out.println("No Rows Available in the table");
               this.massage = this.massage + "No Rows Available in the table";
            } else {
               while(this.m_userDoc.pbl_bln_isNextRowAvailable("ReportData")) {
                  pw.print(this.m_userDoc.pbl_str_getData("ReportData", 1).toString() + CmWebFile.EOL);
               }

               System.out.println("File writed completely");
            }

            pw.flush();
            fw.close();
            pw.close();
            CmWebFile.download(this.file); // iDempiere: browser download
            this.massage = this.massage + "File Generated Successfully";
         } else {
            if (this.m_int_pid == 1001886 || this.m_int_pid == 1001891) {
               String batchNo = "";
               String division = "";
               String bill_month = "";
               int int_usr_ou_id = 0;
               int doc_type = 4;
               String qry_patameter = " SELECT B_NO , DIV_CODE , BILLING_MONTH FROM MR_DIVISIONWISE_IMPORT  WHERE MR_DIVISIONWISE_IMPORT_ID = " + this.m_int_recID;
               this.m_userDoc.prt_vid_setQuery(qry_patameter);

               try {
                  this.batch = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
                  this.div_code = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
                  this.mr_month = this.m_userDoc.pbl_bln_executeQuery(3);
               } catch (Exception ex) {
                  ex.printStackTrace();
                  return "RtnError: MR Import Failure.";
               }

               System.out.println("MR Month Is ================== " + this.mr_month);
               System.out.println("MR batch ================== " + this.batch);
               System.out.println("MR division Code ================== " + this.div_code);
               cls_MRMigration obj = new cls_MRMigration();
               String str_Path = obj.pbl_getPath_For_Division();
               if (str_Path.equals("")) {
                  return "RtnError: File Path is not Correct";
               }

               String qry_getInfo = " SELECT DOCE_B_ID_REF ,SUBDIV_CODE, DOC_ID , DOC_DOCS_ID_REF , DOC_CURRENTVERSION  FROM LESCOPROD.TBL_DOC_INDEX  INNER JOIN LESCOPROD.TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID   INNER JOIN LESCOPROD.VU_SUBDIV_HIERARCHY ON SUBDIV_ID = DOCE_OU_ID_REF   INNER JOIN LESCOPROD.TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF  WHERE DOC_DOCT_ID_REF = 4   AND BILLCYC_ID = " + this.mr_month + " AND DOCE_B_ID_REF =    " + this.batch + " AND DOCE_CUST_ID_REF = 0  " + " AND DIV_ID =  " + this.div_code;
               this.m_userDoc.pbl_bln_addNewTable("division_Info", qry_getInfo);
               if (!this.m_userDoc.pbl_bln_addNewTable("division_Info", qry_getInfo)) {
                  System.out.println("**** Error in adding new table MR Import Utility");
                  this.m_userDoc.pbl_vid_removeTable("MR_TABLE");
                  return "RtnError: MR Import Failure.";
               }

               while(this.m_userDoc.pbl_bln_isNextRowAvailable("division_Info")) {
                  CustomerMRData req_info = new CustomerMRData();
                  int status = Integer.parseInt(this.m_userDoc.pbl_str_getData("division_Info", "DOC_DOCS_ID_REF"));
                  System.out.println();
                  req_info.setDocument_id(Integer.parseInt(this.m_userDoc.pbl_str_getData("division_Info", "DOC_ID")));
                  req_info.setBatchNo(this.m_userDoc.pbl_str_getData("division_Info", "DOCE_B_ID_REF"));
                  req_info.setSubdivNo(this.m_userDoc.pbl_str_getData("division_Info", "SUBDIV_CODE"));
                  req_info.setStatus(status);
                  req_info.setVersion(Integer.parseInt(this.m_userDoc.pbl_str_getData("division_Info", "DOC_CURRENTVERSION")));
                  this.Cust_mr_info.add(req_info);
               }

               System.out.println("Records in Vector are = " + this.Cust_mr_info.size());
               String msg = obj.copyData_ofTechlogix_DivWise(str_Path);
               if (!msg.equals("")) {
                  return msg;
               }

               Enumeration<String> Keys = obj.div_importData.keys();
               if (Keys.hasMoreElements()) {
                  int div_id = 0;
                  String key = (String)Keys.nextElement();
                  CustomerMRData val = (CustomerMRData)obj.div_importData.get(key);
                  int batch_id = Integer.parseInt(val.getBatchNo());
                  int subd = Integer.parseInt(val.getSubdivNo());
                  String qry_divCode = "SELECT MAX(DIV_ID) FROM VU_SUBDIV_HIERARCHY WHERE SUBDIV_CODE = " + subd;
                  this.m_userDoc.prt_vid_setQuery(qry_divCode);

                  try {
                     div_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
                  } catch (Exception ex) {
                     ex.printStackTrace();
                     return "RtnError: MR Import Failure.";
                  }

                  System.out.println("Division id From Front End Form is " + this.div_code);
                  System.out.println("Division id From File is  " + div_id);
                  System.out.println("Batch NO From Front End Form is " + this.batch);
                  System.out.println("Batch NO From File is  " + batch_id);
                  if (batch_id != this.batch) {
                     return "RtnError: Given Batch No is Not Matched To Batch NO that is in Import File ";
                  }

                  if (div_id != this.div_code) {
                     return "RtnError: Given Division Code is Not Matched To Division Code that is in Import File ";
                  }
               }

               String str_string1 = "SELECT UUSR_OU_ID_REF FROM TBL_USERS WHERE UUSR_ID = " + this.m_int_UserID;
               this.m_userDoc.prt_vid_setQuery(str_string1);

               try {
                  int_usr_ou_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
               } catch (Exception var48) {
                  int_usr_ou_id = 0;
               }

               String WarnigMsg = "";
               String WarningMsg2 = "";
               String ret_msg = "";
               String WarningMsg3 = "";
               Object[] options = new Object[]{"OK"};
               int rec_id = 0;

               for(int i = 0; i < this.Cust_mr_info.size(); ++i) {
                  this.m_userDoc.prt_vid_setQuery("SELECT MR_K_TAB1_ID.NEXTVAL FROM DUAL");

                  try {
                     rec_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
                  } catch (Exception var47) {
                     System.out.println("**** Error in getting MR_K_TAB1_ID sequence nexval ");
                  }

                  int doc_id = ((CustomerMRData)this.Cust_mr_info.get(i)).getDocument_id();
                  int b_no = Integer.parseInt(((CustomerMRData)this.Cust_mr_info.get(i)).getBatchNo());
                  int subdiv = Integer.parseInt(((CustomerMRData)this.Cust_mr_info.get(i)).getSubdivNo());
                  int status = ((CustomerMRData)this.Cust_mr_info.get(i)).getStatus();
                  int version = ((CustomerMRData)this.Cust_mr_info.get(i)).getVersion();
                  System.out.print(" Doc id    = " + doc_id);
                  System.out.print(" batch id  = " + b_no);
                  System.out.print(" subdiv id = " + subdiv);
                  System.out.print(" Status id = " + status);
                  System.out.print(" New Record Id = " + rec_id);
                  System.out.println();
                  WarnigMsg = "There is Some Data Allready Entered Of This Batch " + b_no + " And  Subdivision " + subdiv + " OF Given Division , DO YOu Want To Re Import This File Again ";
                  WarningMsg2 = "MR Already Imported Of This Batch " + b_no + " And  Subdivision " + subdiv + " OF Given Division , So You Can't Import Again . ";
                  WarningMsg3 = "There is Some Problem Occured during Import Of This Batch " + b_no + " And  Subdivision " + subdiv + " OF Given Division , You Can Re Import After Completing This Process Via Subdivision Import ";
                  if (status == 1) {
                     int n = JOptionPane.showOptionDialog((Component)null, "Pre-Enter Not Generated Of This Batch " + b_no + " And  Subdivision " + subdiv + " OF Given Division , First Generate The Pre-Enter And Then Import the File Of This Subdivision .", "INFO Massage", -1, 3, (Icon)null, options, options[0]);
                  } else if (status != 2 && status != 17 && status != 58) {
                     JOptionPane.showOptionDialog((Component)null, WarningMsg2, " INFO Massage ", -1, 3, (Icon)null, options, options[0]);
                  } else {
                     if (status != 17) {
                        int dialogButton = 0;
                        int dialogResult = CmWebFile.confirm(WarnigMsg);
                        if (dialogResult != 0) {
                           System.out.println("You Are Not Interested In Re Importing File , SO Ignore This :");
                           continue;
                        }

                        System.out.println("Granted Permission of Re Importing ,  SO GO Ahead : ");
                     }

                     boolean value = obj.loadDataForMRKeyPunch(new pbl_cls_Document(), b_no, subdiv, 4, "General", doc_id, status, rec_id);
                     if (!value) {
                        JOptionPane.showOptionDialog((Component)null, WarningMsg3, " Error Massage ", -1, 3, (Icon)null, options, options[0]);
                     } else {
                        ret_msg = obj.divWise_ImportData(obj.div_importData, doc_id, rec_id, this.m_userDoc, b_no, subdiv, this.m_int_UserID, int_usr_ou_id, doc_type, status, version);
                        int index = ret_msg.indexOf("RtnError:");
                        if (index >= 0) {
                           JOptionPane.showOptionDialog((Component)null, WarningMsg3, " Error Massage ", -1, 3, (Icon)null, options, options[0]);
                        }
                     }
                  }
               }

               System.out.println("Records are in division wise File is =  " + obj.div_importData.size());
               return ret_msg;
            }

            if (this.m_int_pid == 1001869 || this.m_int_pid == 1001860) {
               String batchNo = "";
               String subdivCode = "";
               String consumerNo = "";
               int currentversion = 0;
               System.out.println();
               String query = "SELECT BILLING_CYCLE , ACR_DOC_ID_REF , batchno , subdiv FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = " + this.m_int_recID;
               this.m_userDoc.prt_vid_setQuery(query);

               try {
                  this.mr_month = this.m_userDoc.pbl_bln_executeQuery(1);
                  this.mr_doc_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
                  this.batch = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
                  this.subd = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(4));
               } catch (Exception ex) {
                  ex.printStackTrace();
                  return "RtnError: MR Import Failure.";
               }

               System.out.println("MR Month Is ================== " + this.mr_month);
               System.out.println("MR Document Is ================== " + this.mr_doc_id);
               String q = " SELECT DOC_DOCS_ID_REF , DOC_DOCT_ID_REF , DOC_CURRENTVERSION  FROM TBL_DOC_INDEX WHERE DOC_ID = " + this.mr_doc_id;
               this.m_userDoc.prt_vid_setQuery(q);

               try {
                  this.status = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
                  this.int_doct_id = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(2));
                  currentversion = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(3));
               } catch (Exception e) {
                  e.printStackTrace();
               }

               System.out.println("MR Stataus = " + this.status);
               if (this.status != 2 && this.status != 17 && this.status != 58) {
                  System.out.println("..........MR OF THIS BATCH ALLREADY IMPORTED.........");
                  return "RtnError: MR OF THIS BATCH ALLREADY IMPORTED.";
               }

               if (this.status != 17) {
                  int dialogButton = 0;
                  int dialogResult = CmWebFile.confirm("There is Some Data Allready Entered , DO YOu Want To Re Import This File Again ");
                  if (dialogResult != 0) {
                     System.out.println("You Are Not Interested In Re Importing File , SO Stop Here :");
                     return "";
                  }

                  System.out.println("Granted Permission of Re Importing ,  SO GO Ahead");
               }

               String str_string1 = "SELECT UUSR_OU_ID_REF FROM TBL_USERS WHERE UUSR_ID = " + this.m_int_UserID;

               try {
                  pbl_cls_CMDocument cmdoc_doc = new pbl_cls_CMDocument();
                  cmdoc_doc.prt_vid_setQuery(str_string1);
                  this.m_int_OU_ID = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
               } catch (Exception var44) {
                  this.m_int_OU_ID = 0;
               }

               this.str_query = "SELECT TO_CHAR(BILLCYC_MONTH,'YYYYMM') FROM TBL_MD_BILLINGCYCLES  WHERE  to_char(BILLCYC_MONTH,'Month yyyy') = '" + this.mr_month + "'";
               this.m_userDoc.prt_vid_setQuery(this.str_query);

               try {
                  this.m_bill_month = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
               } catch (Exception ex) {
                  ex.printStackTrace();
                  return "RtnError: MR Import Failure.";
               }

               System.out.println("Billing Month  = " + this.m_bill_month);
               cls_MRMigration obj = new cls_MRMigration();
               String str_Path = obj.pbl_str_GetFilePath();
               if (str_Path.equals("")) {
                  return "RtnError: File Path is not Correct";
               }

               if (this.batch != Integer.parseInt(obj.str_BatchNo) || this.subd != Integer.parseInt(obj.str_Subdiv_code)) {
                  System.out.println("Dat File Batch No " + obj.str_BatchNo + " AND SUBDIV" + obj.str_Subdiv_code + " IS NOT MATCHED WITH GIVEN BATCH NO " + this.batch + " AND SUBDIV " + this.subd + " ..");
                  return "RtnError: Dat File Batch No " + obj.str_BatchNo + " AND SUBDIV" + obj.str_Subdiv_code + " IS NOT MATCHED WITH GIVEN BATCH NO " + this.batch + " AND SUBDIV " + this.subd + " .";
               }

               this.str_query = "SELECT DOC_ID \n FROM TBL_DOC_INDEX \n INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF \n INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF \n WHERE DOC_DOCT_ID_REF = 4 \n AND DOC_DOCS_ID_REF IN (17,2,58) \n AND TO_CHAR(BILLCYC_MONTH,'YYYYMM') = " + this.m_bill_month + " \n" + " AND DOCE_CUST_ID_REF = 0 \n" + " AND DOCE_B_ID_REF = " + obj.str_BatchNo + " \n" + " AND OU_CODE =  " + obj.str_Subdiv_code;
               System.out.println("query for getting document =========    " + this.str_query);
               this.m_userDoc.prt_vid_setQuery(this.str_query);

               try {
                  this.int_doc_id_ref = Integer.parseInt(this.m_userDoc.pbl_bln_executeQuery(1));
               } catch (Exception ex) {
                  ex.printStackTrace();
                  this.int_doc_id_ref = 0;
               }

               if (this.int_doc_id_ref == 0) {
                  return "RtnError: Invalid Document Status for MR Import.";
               }

               System.out.println("document id for updation is ...... " + this.int_doc_id_ref);
               String str_rtn = obj.copyData_ofTechlogix(str_Path, this.int_doc_id_ref, this.m_int_recID, this.m_userDoc, this.batch, this.subd, this.m_int_UserID, this.m_int_OU_ID, this.int_doct_id, currentversion, this.status);
               System.out.println("return value from copy data  = " + str_rtn);
               this.massage = str_rtn;
               this.m_pi.refreshWindow(0);
               this.m_pi.refreshWindow(1);
               this.m_pi.refreshWindow(2);
            }
         }

         return this.massage;
      }
   }
}
