// Port of Compiere org.compiere.apps.cm.DTCMStateManager, taken from the decompiled Compiere.jar (03 Aug 2026; the team lead source is older). Unchanged except
// the package and the lines marked "iDempiere:" (file / folder chooser = browser upload / download, question boxes, window calls).
package com.lesco.process.process.cm;

import java.awt.Component;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.StringTokenizer;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import org.compiere.process.ProcessInfo;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

public class DTCMStateManager extends SvrProcess {
   /** iDempiere: Compiere doIt is legacyDoIt; its result is converted by CmProcessInfo, file dialogs by CmWebFile */
   protected String doIt() throws Exception {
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
   CmProcessInfo m_pi_ProcessInfo; // iDempiere: was ProcessInfo
   String m_ErrorString = "";
   int m_int_parentLink = 0;
   pbl_cls_CMDocument cmdoc_doc = new pbl_cls_CMDocument();
   String str_query;
   String massage = "";
   File file = null;
   String path = "";

   protected String legacyDoIt() throws Exception {
      System.out.println("Class DTCMStateManager started ........");
      this.m_pi_ProcessInfo = new CmProcessInfo(this.getProcessInfo()); // iDempiere: was getProcessInfo()
      int int_pid = this.m_pi_ProcessInfo.getAD_Process_ID();
      this.m_int_recID = this.m_pi_ProcessInfo.getRecord_ID();
      this.m_int_UserID = this.m_pi_ProcessInfo.getAD_User_ID();
      this.m_int_OU_ID = this.m_pi_ProcessInfo.getAD_Org_ID();
      String str_string1 = " SELECT UUSR_OU_ID_REF FROM TBL_USERS  WHERE UUSR_ID = " + this.m_int_UserID + " AND " + " uusr_doc_id_ref = (select max(uusr_doc_id_ref) FROM TBL_USERS WHERE UUSR_ID = " + this.m_int_UserID + ")";

      try {
         pbl_cls_CMDocument cmdoc_doc = new pbl_cls_CMDocument();
         cmdoc_doc.prt_vid_setQuery(str_string1);
         this.m_int_OU_ID = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
      } catch (Exception var36) {
         this.m_int_OU_ID = 0;
      }

      System.out.println("m_int_UserID == " + this.m_int_UserID);
      System.out.println("m_int_OU_ID = " + this.m_int_OU_ID);
      if (int_pid == 1002924) {
         System.out.println("*  ALLOW EDIT DT MR *");
         System.out.println("In allow edit process name");
         this.str_query = "SELECT TBL_DOC_INDEX.DOC_ID FROM MR_CP_Tab2 \n INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = MR_CP_TAB2.DOC_ID \n WHERE ISSELECTED_DT = 'Y' AND MR_CP_TAB1_ID = " + this.m_int_recID;
         this.cmdoc_doc = new pbl_cls_CMDocument();
         this.cmdoc_doc.prt_vid_setQuery(this.str_query);
         int doc_id = 0;

         try {
            doc_id = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(1));
         } catch (Exception var21) {
         }

         System.out.println("{ ? = call FNC_ALLOWEDIT_DTMR(" + doc_id + "," + this.m_int_UserID + "," + this.m_int_OU_ID + ") }");
         if (!this.cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_ALLOWEDIT_DTMR(" + doc_id + "," + this.m_int_UserID + "," + this.m_int_OU_ID + ") }")) {
            return "RtnError: Document Allow Edit Failure";
         } else {
            this.cmdoc_doc.prt_vid_setQuery("UPDATE MR_CP_TAB2 SET ISSELECTED='N', MR_DOCS_ID_REF = 7, STATUS = 'Editing Allowed' WHERE DOC_ID = " + doc_id + " AND  ISSELECTED_DT='Y' AND MR_CP_TAB1_ID = " + this.m_int_recID);
            this.cmdoc_doc.pbl_bln_executeQuery();
            this.m_pi_ProcessInfo.refreshWindow(1);
            this.m_pi_ProcessInfo.refreshWindow(2);
            return "Document Allow Edit Successfully";
         }
      } else {
         if (int_pid == 1002739) {
            System.out.println("*************************************************");
            System.out.println("*     \tImporting dt PITC\t\t\t        \t*");
            System.out.println("*************************************************");
            int int_billcyc_id = 0;
            String str = " select  DOC_ID  , BATCHNO, SUBDIV from MR_K_TAB1 where MR_K_TAB1_ID = " + this.m_int_recID;
            int batch = 0;
            int subdiv = 0;
            int docid = 0;
            this.cmdoc_doc.prt_vid_setQuery(str);

            try {
               docid = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(1));
               batch = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(2));
               subdiv = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(3));
            } catch (Exception e) {
               e.printStackTrace();
            }

            this.cmdoc_doc.prt_vid_setQuery("SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = " + docid);
            int_billcyc_id = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(1));
            File uploaded = CmWebFile.upload("Select the .DAT file"); // iDempiere: was JFileChooser
            int result = uploaded == null ? 1 : 0;
            if (result == 0) {
               File selectedFile = uploaded;
               String filePath = selectedFile.getAbsolutePath();
               if (!filePath.toLowerCase().endsWith(".dat")) {
                  return "RtnError: " + "Please select a valid .DAT file."; // iDempiere: was a message box
               }

               System.out.println("Selected file: " + filePath);
               String str_fromfile = this.processDataFile(filePath, this.cmdoc_doc, batch, subdiv, docid, int_billcyc_id);
               if (str_fromfile.equals("1")) {
                  String str_return1 = "";
                  this.cmdoc_doc.pbl_bln_StartTransaction();
                  String str_return = this.cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString3("{ ? = call FNC_DT_MR_IMPORT(" + this.m_int_recID + "," + this.m_int_UserID + "," + this.m_int_OU_ID + " ," + batch + " , " + subdiv + " , " + docid + " , " + int_billcyc_id + " ) }");
                  if (str_return.equals("1")) {
                     if (this.cmdoc_doc.pbl_bln_CommitTransaction()) {
                        this.cmdoc_doc.pbl_bln_StartTransaction();
                        str_return1 = this.cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString3("{ ? = call FNC_RECONCILE_MR_DT(" + this.m_int_recID + "," + docid + ", 155  ) }");
                        if (!str_return.equals("1")) {
                           this.cmdoc_doc.pbl_bln_RollbackTransaction();
                           return str_return;
                        }

                        str_return1 = this.cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString3("{ ? = call FNC_SAVE_DT_MR(" + this.m_int_recID + " ) }");
                        if (str_return.equals("1")) {
                           if (this.cmdoc_doc.pbl_bln_CommitTransaction()) {
                              this.m_pi_ProcessInfo.refreshWindow(0);
                              this.m_pi_ProcessInfo.refreshWindow(1);
                              this.m_pi_ProcessInfo.refreshWindow(2);
                              return "Import successfully ";
                           }

                           this.cmdoc_doc.pbl_bln_RollbackTransaction();
                        }
                     } else {
                        this.cmdoc_doc.pbl_bln_RollbackTransaction();
                     }

                     return "File import successfully ";
                  }

                  this.cmdoc_doc.pbl_bln_RollbackTransaction();
                  return str_return;
               }

               return str_fromfile;
            }

            System.out.println("No file selected.");
         } else {
            if (int_pid == 1002737) {
               pbl_cls_CMDocument m_userDoc = new pbl_cls_CMDocument();
               System.out.println("*************************************************");
               System.out.println("*     \tGenerating DAT File\t\t\t        \t*");
               System.out.println("*************************************************");
               System.out.println(" BILLCYC ID **********************  BY NAJIB ");
               String Str_billcyc_id = "    SELECT DISTINCT  TBL_DOC_INDEX.DOC_BILLCYC_ID_REF \n  FROM TBL_DOC_INDEX \n INNER JOIN MR_K_TAB1 ON MR_K_TAB1.ACR_DOC_ID_REF    = TBL_DOC_INDEX.DOC_ID \n    WHERE MR_K_TAB1.MR_K_TAB1_ID =  " + this.m_int_recID;
               m_userDoc.prt_vid_setQuery(Str_billcyc_id);
               int int_billcyc_id = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
               System.out.println(" BILLCYC ID **********************" + int_billcyc_id + "##########################   ");
               String str = " select DOC_ID,BATCHNO,SUBDIV from MR_K_TAB1 where MR_K_TAB1_ID = " + this.m_int_recID;
               int batch = 0;
               int subdiv = 0;
               int docid = 0;
               int doc_type = 0;
               int month = 0;
               int year = 0;
               m_userDoc.prt_vid_setQuery(str);

               try {
                  docid = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
                  batch = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(2));
                  subdiv = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(3));
               } catch (Exception e) {
                  e.printStackTrace();
               }

               System.out.println("doc_id=" + Integer.toString(docid) + " batch=" + Integer.toString(batch) + " subdiv=" + Integer.toString(subdiv));
               String query = " select NVL(doc_doct_id_ref,0) ,  to_char(billcyc_month , 'MM')  , to_char(billcyc_month , 'YYYY') \n from tbl_doc_index  inner join tbl_md_billingcycles on doc_billcyc_id_ref = billcyc_id \t\n where doc_docs_id_ref not in (3,6) and doc_id =" + docid;

               try {
                  m_userDoc.prt_vid_setQuery(query);
                  doc_type = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
                  month = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(2));
                  year = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(3));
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

               if (doc_type != 155) {
                  this.massage = "RtnError: Export Failure Doc is not Found";
                  return this.massage;
               }

               String str_data_qry = "";
               if (doc_type == 155) {
                  str_data_qry = this.pbl_str_preneterFile(batch, subdiv, int_billcyc_id);
               }

               System.out.println("qry: \n" + str_data_qry);
               if (batch != 0 && subdiv != 0) {
                  String str_batch = Integer.toString(batch);
                  System.out.println("str_batch:" + str_batch);
                  if (str_batch.length() == 1) {
                     str_batch = '0' + str_batch;
                  }

                  if (true) { // iDempiere: was the folder chooser
                     this.file = CmWebFile.newFile("TRMF-" + subdiv + "-B" + str_batch + "-M" + year + (String.valueOf(month).length() == 1 ? "0" : "") + month + ".DAT"); // iDempiere: browser download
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

                  String str_query = "SELECT 'H'|| MAX(SUBSTR(subdiv_code, 0, 4)) || LPAD(MAX(dt_b_id_ref), 2, '0') || MAX(TO_CHAR(BILLCYC_MONTH, 'YYYYMM')) || LPAD(COUNT(*), 7, '0') FROM TBL_MD_DISTTRANSFORMERS INNER JOIN vu_subdiv_hierarchy ON subdiv_id = DT_OU_ID_REF INNER JOIN TBL_MD_DTMETERDETAILS ON DTM_DT_ID_REF = DT_ID AND DTM_SETNO = 1 AND DTM_METERCATEGORY = 1 INNER JOIN TBL_MD_FEEDERS ON F_ID = DT_F_ID_REF INNER JOIN tbl_md_billingcycles ON 1 = 1 AND billcyc_id = " + int_billcyc_id + "  " + "WHERE dt_b_id_ref = " + batch + " AND dt_status = 1 AND subdiv_code = " + subdiv + " ";
                  m_userDoc.prt_vid_setQuery(str_query);
                  String str_header = m_userDoc.pbl_bln_executeQuery(1);
                  System.out.println("qry:" + str_data_qry);
                  FileWriter fw = new FileWriter(this.path);
                  PrintWriter pw = new PrintWriter(fw);
                  pw.print(str_header + CmWebFile.EOL);
                  System.out.println(" header:  " + str_header);
                  if (!m_userDoc.pbl_bln_addNewTable("ReportData", str_data_qry)) {
                     System.out.println("No Rows Available in the table");
                     this.massage = this.massage + "No Rows Available in the table";
                  } else {
                     while(m_userDoc.pbl_bln_isNextRowAvailable("ReportData")) {
                        pw.print(m_userDoc.pbl_str_getData("ReportData", 1).toString() + CmWebFile.EOL);
                     }

                     System.out.println("File writed completely");
                  }

                  pw.flush();
                  fw.close();
                  pw.close();
                  CmWebFile.download(this.file); // iDempiere: browser download
                  return "File Generated Successfully";
               }

               return "RtnError: Give  Batch and Subdivision.";
            }

            if (int_pid == 1002735) {
               System.out.println("In keypunch mr process name");
               String[] names = new String[1];
               names[0] = "mr_cp_tab2";
               pbl_cls_CMDocument cmdoc_doc = new pbl_cls_CMDocument();
               String str_query = "SELECT DOC_DOCS_ID_REF,DOC_DOCT_ID_REF,TBL_DOC_INDEX.DOC_ID FROM MR_CP_TAB2  INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = MR_CP_TAB2.DOC_ID  WHERE ISSELECTED_DT = 'Y' AND MR_CP_TAB1_ID =  " + this.m_int_recID;
               cmdoc_doc.prt_vid_setQuery(str_query);
               int int_docs_id = 0;
               int int_doct_id = 0;
               int int_doc_id = 0;

               try {
                  int_docs_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
               } catch (Exception var26) {
               }

               try {
                  int_doct_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(2));
               } catch (Exception var25) {
               }

               try {
                  int_doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(3));
               } catch (Exception var24) {
               }

               if (int_docs_id != 3 && int_docs_id != 6) {
                  if (!cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB2", "SELECT * FROM MR_CP_TAB2 WHERE ISSELECTED_DT = 'Y' AND MR_CP_TAB1_ID =  " + this.m_int_recID)) {
                     System.out.println("**** Error in adding new table MR_CP_TAB2");
                     cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                     return "RtnError: DT Keypunch form openning failure";
                  }

                  if (cmdoc_doc != null) {
                     if (this.pbl_bln_generateDataForMRKeypunch(cmdoc_doc)) {
                        cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                        this.m_pi_ProcessInfo.setWindowRecID(this.m_int_parentLink);
                        return "StartWindowFromProcess: " + this.pbl_str_showWindow("DT MR Keypunch");
                     }

                     cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                     return "RtnError: DT Keypunch form openning failure";
                  }

                  return "Document not created";
               }

               return "RtnError: Invalid Document Status (Filter Again)!";
            }

            if (int_pid == 1002749) {
               System.out.println("View detail DT MR");
               String[] names = new String[1];
               names[0] = "mr_cp_tab2";
               pbl_cls_CMDocument cmdoc_doc = new pbl_cls_CMDocument();
               String str_query = "SELECT DOC_DOCS_ID_REF,DOC_DOCT_ID_REF,TBL_DOC_INDEX.DOC_ID FROM MR_CP_TAB2  INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = MR_CP_TAB2.DOC_ID  WHERE ISSELECTED_DT = 'Y' AND MR_CP_TAB1_ID =  " + this.m_int_recID;
               cmdoc_doc.prt_vid_setQuery(str_query);
               int int_docs_id = 0;
               int int_doct_id = 0;
               int int_doc_id = 0;

               try {
                  int_docs_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
               } catch (Exception var29) {
               }

               try {
                  int_doct_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(2));
               } catch (Exception var28) {
               }

               try {
                  int_doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(3));
               } catch (Exception var27) {
               }

               if (!cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB2", "SELECT * FROM MR_CP_TAB2 WHERE ISSELECTED_DT = 'Y' AND MR_CP_TAB1_ID =  " + this.m_int_recID)) {
                  System.out.println("**** Error in adding new table MR_CP_TAB2");
                  cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                  return "RtnError: DT Keypunch view openning failure";
               }

               if (cmdoc_doc != null) {
                  System.out.println(" end Start viewing 1 ");
                  if (this.pbl_bln_generateDataForMRKeypunch(cmdoc_doc)) {
                     System.out.println("Start viewing ");
                     cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                     this.m_pi_ProcessInfo.setWindowRecID(this.m_int_parentLink);
                     return "StartWindowFromProcess: " + this.pbl_str_showWindow("DT keypunch View");
                  }

                  System.out.println(" end Start viewing else case ");
                  cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                  return "RtnError: DT Keypunch view openning failure";
               }

               return "Document not created";
            }

            if (int_pid == 1002755) {
               System.out.println("Start pre enter batch wise.. ");
               int int_batch = 0;
               int int_billcyc = 0;
               this.cmdoc_doc.prt_vid_setQuery("select MR_CP_B_ID_REF , MR_CP_BILLCYC_ID_REF  from DT_MR_BWISE_PREENTER_TAB1 where MR_CP_TAB1_ID = " + this.m_int_recID + " ");

               try {
                  int_batch = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(1));
               } catch (Exception var34) {
               }

               try {
                  int_billcyc = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(2));
               } catch (Exception var33) {
               }

               this.cmdoc_doc.pbl_bln_StartTransaction();
               String str_return = this.cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString3("{ ? = call FNC_GENRATE_DT_PREENTER( " + int_batch + ", " + int_billcyc + ", " + this.m_int_recID + "," + this.m_int_UserID + " ) }");
               if (!str_return.equals("1")) {
                  this.cmdoc_doc.pbl_bln_RollbackTransaction();
                  return str_return;
               }

               if (this.cmdoc_doc.pbl_bln_CommitTransaction()) {
                  this.m_pi_ProcessInfo.setCloseWindow();
                  return "Batch (" + int_batch + ") Pre Enter Generate successfully ";
               }

               this.cmdoc_doc.pbl_bln_RollbackTransaction();
            } else {
               if (int_pid == 1000128) {
                  System.out.println("In allow edit process name");
                  this.str_query = "SELECT DOC_DOCT_ID_REF,TBL_DOC_INDEX.DOC_ID FROM MR_CP_TAB2 \n INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = MR_CP_TAB2.DOC_ID \n WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID = " + this.m_int_recID;
                  this.cmdoc_doc = new pbl_cls_CMDocument();
                  this.cmdoc_doc.prt_vid_setQuery(this.str_query);
                  int doct_id = 0;
                  int doc_id = 0;

                  try {
                     doct_id = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(1));
                  } catch (Exception var31) {
                  }

                  try {
                     doc_id = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(2));
                  } catch (Exception var30) {
                  }

                  if (doct_id == 155 && this.m_int_UserID != 0 && this.m_int_UserID != 1001655) {
                     return "RtnError: You are not Allowed to Edit MR";
                  }

                  if (!this.cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB2", "SELECT * FROM MR_CP_TAB2 WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  " + this.m_int_recID)) {
                     System.out.println("**** Error in adding new table MR_CP_TAB2");
                     this.cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                     return "RtnError: Editing allowed failure";
                  }

                  if (this.cmdoc_doc != null) {
                     if (!this.pbl_bln_allowMREditing(this.cmdoc_doc)) {
                        this.cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                        return "RtnError: Failure (Allow Edit)";
                     }

                     this.cmdoc_doc.prt_vid_setQuery("UPDATE MR_CP_TAB2 SET ISSELECTED='N', MR_DOCS_ID_REF = 7, STATUS = 'Editing Allowed' WHERE ISSELECTED='Y' AND MR_CP_TAB1_ID = " + this.m_int_recID);
                     this.cmdoc_doc.pbl_bln_executeQuery();
                     this.cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                     this.m_pi_ProcessInfo.refreshWindow(1);
                     return "Successfully (Allow Edit)";
                  }

                  return "Document not created";
               }

               if (int_pid == 1002922) {
                  System.out.println("In  process Reconcile");
                  int int_billcyc_id_ref = 0;
                  this.cmdoc_doc = new pbl_cls_CMDocument();
                  int int_doc_id = this.prv_int_getDocumentID("mr_k_tab1");
                  if (int_doc_id == -1) {
                     System.out.println("Invalid document id in Reconcile");
                  }

                  System.out.println("{ ? = call FNC_RECONCILE_MR_DT (" + this.m_int_recID + "," + int_doc_id + ",155) }");
                  String str_return = this.cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR_DT(" + this.m_int_recID + "," + int_doc_id + ",155 ) }");
                  if (!str_return.equals("1")) {
                     System.out.println("MR not Reconcile");
                     return "RtnError: Reconcilation Failure\n" + str_return;
                  }

                  this.m_pi_ProcessInfo.refreshWindow(0);
                  this.m_pi_ProcessInfo.refreshWindow(1);
                  this.m_pi_ProcessInfo.refreshWindow(2);
                  return "Reconciled Successfully";
               }

               if (int_pid == 1002743) {
                  this.cmdoc_doc.pbl_bln_StartTransaction();
                  String str_return = this.cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString3("{ ? = call FNC_DT_MR_SUBMIT(" + this.m_int_recID + "," + this.m_int_UserID + "," + this.m_int_OU_ID + "  ) }");
                  if (!str_return.equals("1")) {
                     this.cmdoc_doc.pbl_bln_RollbackTransaction();
                     return str_return;
                  }

                  if (this.cmdoc_doc.pbl_bln_CommitTransaction()) {
                     this.m_pi_ProcessInfo.setCloseWindow();
                     return "Submit successfully ";
                  }

                  this.cmdoc_doc.pbl_bln_RollbackTransaction();
               }
            }
         }

         if (int_pid == 1002751) {
            this.cmdoc_doc.pbl_bln_StartTransaction();
            String str_return = this.cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString3("{ ? = call FNC_DT_MR_FINALIZED(" + this.m_int_recID + "," + this.m_int_UserID + "," + this.m_int_OU_ID + "  ) }");
            System.out.println("str_return is " + str_return);
            if (!str_return.equals("1")) {
               this.cmdoc_doc.pbl_bln_RollbackTransaction();
               return str_return;
            }

            if (this.cmdoc_doc.pbl_bln_CommitTransaction()) {
               this.m_pi_ProcessInfo.refreshWindow(0);
               this.m_pi_ProcessInfo.refreshWindow(1);
               this.m_pi_ProcessInfo.refreshWindow(2);
               return "Finalized successfully ";
            }

            this.cmdoc_doc.pbl_bln_RollbackTransaction();
         }

         if (int_pid == 1002741) {
            System.out.println("***Save DT MR HERE ................. ");
            String strQuery = "";
            int int_doc_type = 0;
            int int_doc_id = this.prv_int_getDocumentID("mr_k_tab1");
            strQuery = "select doc_doct_id_ref from tbl_doc_index where doc_id = " + int_doc_id;
            this.cmdoc_doc.prt_vid_setQuery(strQuery);

            try {
               int_doc_type = Integer.parseInt(this.cmdoc_doc.pbl_bln_executeQuery(1));
            } catch (Exception var32) {
               System.out.println("***** Invalid Document Type ");
            }

            strQuery = "update DT_MR_MDI_K_TAB4 set ISOVERLOOKED = 'N' where  EXCEPTIONS is null and MR_K_TAB1_ID = " + this.m_int_recID;
            this.cmdoc_doc.prt_vid_setQuery(strQuery);
            this.cmdoc_doc.pbl_bln_executeQuery();
            if (!this.cmdoc_doc.pbl_bln_addNewTable("MR_K_TAB1", "SELECT * FROM MR_K_TAB1 WHERE MR_K_TAB1_ID =  " + this.m_int_recID)) {
               System.out.println("**** Error in adding new table MR_K_TAB1");
               return "RtnError: Document not saved";
            } else if (!this.cmdoc_doc.pbl_bln_addNewTable("DT_MR_MDI_K_TAB4", "SELECT * FROM DT_MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID =  " + this.m_int_recID)) {
               System.out.println("**** Error in adding new table DT_MR_MDI_K_TAB4");
               return "RtnError: Document not saved";
            } else if (this.pbl_bln_saveDTMRPreEnter(this.cmdoc_doc)) {
               this.cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
               this.cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
               this.cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");
               return "Document Saved Successfully";
            } else {
               this.cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
               this.cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
               this.cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");
               return "RtnError: Document not saved";
            }
         } else if (int_pid == 1001190) {
            System.out.println("******************** SELECT ERROR IS CLICKED");
            this.cmdoc_doc = new pbl_cls_CMDocument();
            String strQuery = "Update MR_K_TAB2 SET ISOVERLOOKED = 'Y' Where NOT EXCEPTIONS IS NULL  and MR_K_TAB1_ID = " + this.m_int_recID;
            this.cmdoc_doc.prt_vid_setQuery(strQuery);
            this.cmdoc_doc.pbl_bln_executeQuery();
            this.m_pi_ProcessInfo.refreshWindow(1);
            return "";
         } else {
            if (int_pid != 1001547) {
            }

            return "Nothing to Do in process ";
         }
      }
   }

   public boolean pbl_bln_saveDTMRPreEnter(pbl_cls_CMDocument p_doc_userData) {
      p_doc_userData.pbl_bln_StartTransaction();
      System.out.println("{ ? = call FNC_SAVE_DT_MR(" + this.m_int_recID + ") }");
      if (!p_doc_userData.pbl_bln_StartTransaction_CS("{ ? = call FNC_SAVE_DT_MR(" + this.m_int_recID + ") }")) {
         System.out.println("MR not Saved Successfully");
         return false;
      } else {
         p_doc_userData.pbl_bln_CommitTransaction();
         System.out.println("FNC_SAVE_DT_MR is here ");
         return true;
      }
   }

   public String pbl_str_preneterFile(int batch, int subdiv, int int_billcyc_id) {
      return " SELECT \n  TO_CHAR(BILLCYC_MONTH,'YYYYMM')|| \n  LPAD( DT_B_ID_REF,2,0)||''|| \n   SUBDIV_CODE||''||LPAD( \n   DT_CONSUMERNO,7,0)|| \n   lpad(DT_NODECODE,12,0)|| \n RPAD(SUBSTR(NVL(DT_TRANSFORMERLOCATION,' '),1,50),50,' ')|| \n '000000'||  \n '00000000000000'||  \n 2|| \n LPAD(F_CODE,6,0) \n || \n MAX(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 3  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000.000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000.000')))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 3 THEN DTM_RESETNO ELSE 0 END,3,0))||   \n MAX(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 1  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 1 THEN DTM_METERNUMBER ELSE '' END,' '),15,' '))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 1 THEN DTM_MANUF_ID_REF ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 2 THEN DTM_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END, '000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))||   \n MAX(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 2  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)||   \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 2 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 1  AND DTM_METERCATEGORY = 2 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))||   \n  MAX(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 3  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000.000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000.000')))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 3 THEN DTM_RESETNO ELSE 0 END,3,0))||   \n MAX(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 1  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 1 THEN DTM_METERNUMBER ELSE '' END,' '),15,' '))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 1 THEN DTM_MANUF_ID_REF ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 2 THEN DTM_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 2  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)||   \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 2 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 2  AND DTM_METERCATEGORY = 2 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))||   \n  MAX(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 3  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000.000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000.000')))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 3 THEN DTM_RESETNO ELSE 0 END,3,0))||   \n MAX(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 1  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 1 THEN DTM_METERNUMBER ELSE '' END,' '),15,' '))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 1 THEN DTM_MANUF_ID_REF ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 2 THEN DTM_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 2  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)||   \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 2 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 3  AND DTM_METERCATEGORY = 2 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))||   \n  MAX(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 3  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000.000')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 3 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000.000')))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 3 THEN DTM_RESETNO ELSE 0 END,3,0))||   \n MAX(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 1  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)|| \n MAX(LPAD(NVL(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 1 THEN DTM_METERNUMBER ELSE '' END,' '),15,' '))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 1 THEN DTM_MANUF_ID_REF ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| \n MAX(LPAD(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 2 THEN DTM_METERRANGE ELSE 0 END,2,0))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 1 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))||   \n MAX(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 2  THEN CASE WHEN DTM_METERSTATUS<0 THEN 'D' ELSE ''||DTM_METERSTATUS END ELSE '0' END)||   \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 2 THEN NVL(DTM_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(TRIM(TO_CHAR(CASE WHEN DTM_SETNO = 4  AND DTM_METERCATEGORY = 2 THEN NVL(DTM_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| \n MAX(  CASE WHEN CIR_CODE  = 11400 THEN 1104 WHEN CIR_CODE IN ( 11600,11800) THEN 1106 ELSE 1101  END)|| \n LPAD(' ',67,' ') \n From TBL_MD_DISTTRANSFORMERS \n inner join vu_subdiv_hierarchy on subdiv_id = DT_OU_ID_REF \n INNER JOIN TBL_MD_DTMETERDETAILS ON DTM_DT_ID_REF = DT_ID AND DTM_METERSTATUS >=0 \n INNER JOIN TBL_MD_FEEDERS ON F_ID = DT_F_ID_REF \n INNER JOIN tbl_md_billingcycles ON 1=1 AND billcyc_id  = " + int_billcyc_id + "  \n" + " where dt_b_id_ref = " + batch + " and dt_status = 1 and subdiv_code = " + subdiv + " and nvl(dt_ami_flag,0) not in ( 2,5) " + " and dt_id in ( select TRANSFORMER_ID from  dt_mr_mdi_k_tab4 where MR_K_TAB1_ID = " + this.m_int_recID + " ) \n" + " GROUP BY  \n" + "  TO_CHAR(BILLCYC_MONTH,'YYYYMM')|| \n" + "  LPAD( DT_B_ID_REF,2,0)||''||SUBDIV_CODE||''||LPAD( DT_CONSUMERNO,7,0)||lpad(DT_NODECODE,12,0)|| \n" + " RPAD(SUBSTR(NVL(DT_TRANSFORMERLOCATION,' '),1,50),50,' ')|| '000000'||'00000000000000'|| 2|| LPAD(F_CODE,6,0) \n" + " order  BY  \n" + "  TO_CHAR(BILLCYC_MONTH,'YYYYMM')|| \n" + "  LPAD( DT_B_ID_REF,2,0)||''||SUBDIV_CODE||''||LPAD( DT_CONSUMERNO,7,0)||lpad(DT_NODECODE,12,0)|| \n" + " RPAD(SUBSTR(NVL(DT_TRANSFORMERLOCATION,' '),1,50),50,' ')|| '000000'||'00000000000000'|| 2|| LPAD(F_CODE,6,0)  \n";
   }

   public String processDataFile(String filePath, pbl_cls_CMDocument cmdoc_doc, int batch, int subdiv, int docid, int int_billcyc_id) {
      BufferedReader br = null;
      System.out.println("filePath is in func     " + filePath);
      String date_f = "";
      String prefix = "";
      int subdiv_code_f = 0;
      int batch_f = 0;
      String last27Chars = filePath.substring(filePath.length() - 27);
      System.out.println("filePath is in func     " + last27Chars);
      String[] parts = last27Chars.split("-");
      if (parts.length >= 4) {
         prefix = parts[0];
         subdiv_code_f = Integer.parseInt(parts[1]);
         batch_f = Integer.parseInt(parts[2].substring(1));
         date_f = parts[3].substring(1);
         String extension = last27Chars.substring(last27Chars.lastIndexOf(".") + 1);
         System.out.println("Prefix: " + prefix);
         System.out.println("ID: " + subdiv_code_f);
         System.out.println("Code: " + batch_f);
         System.out.println("Date: " + date_f);
         System.out.println("Extension: " + extension);
      } else {
         System.out.println("Unexpected file name format.");
      }

      System.out.println(" file reading start here .....  ");
      System.out.println("subdiv_code_f : " + subdiv_code_f);
      System.out.println("batch_f: " + batch_f);
      System.out.println("date_f: " + date_f);
      System.out.println("subdiv : " + subdiv);
      System.out.println("batch: " + batch);
      System.out.println("prefix: " + prefix);
      if (!prefix.equals("MRTRF")) {
         return "Error: Invalid file. please import valid file";
      } else if (batch_f != batch) {
         return "Error: Please import same batch file. File batch is " + batch_f + " where MR batch is " + batch + " ";
      } else if (subdiv != subdiv_code_f) {
         return "Error: Please import same batch file. File subdivision  is " + subdiv_code_f + " where MR subdivision is " + subdiv + " ";
      } else {
         cmdoc_doc.prt_vid_setQuery("DELETE FROM tbl_PITC_DTMR_DATA WHERE MR_DOC_ID_REF = " + docid + " ");
         cmdoc_doc.pbl_bln_executeQuery();

         try {
            br = new BufferedReader(new FileReader(filePath));
            int int_count = 0;

            String line;
            while((line = br.readLine()) != null) {
               System.out.println("int_count is " + int_count);
               System.out.println("int_count is " + line.length());
               ++int_count;
               if (line.length() != 377) {
                  return "Invlaid record length in line no " + int_count + " ";
               }

               String mr_recno = line.substring(0, 10);
               String mr_ref_n = line.substring(10, 24);
               String mr_total_kwh_meters = line.substring(24, 25);
               String mr_mdi_meter_status_1 = line.substring(25, 26);
               String mr_mdi_prs_read_1 = line.substring(26, 35);
               String mr_mdi_prs_cum_read_1 = line.substring(35, 45);
               String mr_mdi_reset_no_1 = line.substring(45, 48);
               String mr_kwh_meter_status_1 = line.substring(48, 49);
               String mr_kwh_prs_read_1 = line.substring(49, 61);
               String mr_kwh_adv_units_1 = line.substring(61, 70);
               String mr_kvarh_meter_status_1 = line.substring(70, 71);
               String mr_kvarh_prs_read_1 = line.substring(71, 83);
               String mr_kvarh_adv_units_1 = line.substring(83, 92);
               String mr_mdi_meter_status_2 = line.substring(92, 93);
               String mr_mdi_prs_read_2 = line.substring(93, 102);
               String mr_mdi_prs_cum_read_2 = line.substring(102, 112);
               String mr_mdi_reset_no_2 = line.substring(112, 115);
               String mr_kwh_meter_status_2 = line.substring(115, 116);
               String mr_kwh_prs_read_2 = line.substring(116, 128);
               String mr_kwh_adv_units_2 = line.substring(128, 137);
               String mr_kvarh_meter_status_2 = line.substring(137, 138);
               String mr_kvarh_prs_read_2 = line.substring(138, 150);
               String mr_kvarh_adv_units_2 = line.substring(150, 159);
               String mr_mdi_meter_status_3 = line.substring(159, 160);
               String mr_mdi_prs_read_3 = line.substring(160, 169);
               String mr_mdi_prs_cum_read_3 = line.substring(169, 179);
               String mr_mdi_reset_no_3 = line.substring(179, 182);
               String mr_kwh_meter_status_3 = line.substring(182, 183);
               String mr_kwh_prs_read_3 = line.substring(183, 195);
               String mr_kwh_adv_units_3 = line.substring(195, 204);
               String mr_kvarh_meter_status_3 = line.substring(204, 205);
               String mr_kvarh_prs_read_3 = line.substring(205, 217);
               String mr_kvarh_adv_units_3 = line.substring(217, 226);
               String mr_mdi_meter_status_4 = line.substring(226, 227);
               String mr_mdi_prs_read_4 = line.substring(227, 236);
               String mr_mdi_prs_cum_read_4 = line.substring(236, 246);
               String mr_mdi_reset_no_4 = line.substring(246, 249);
               String mr_kwh_meter_status_4 = line.substring(249, 250);
               String mr_kwh_prs_read_4 = line.substring(250, 262);
               String mr_kwh_adv_units_4 = line.substring(262, 271);
               String mr_kvarh_meter_status_4 = line.substring(271, 272);
               String mr_kvarh_prs_read_4 = line.substring(272, 284);
               String mr_kvarh_adv_units_4 = line.substring(284, 293);
               String mr_sub_batch = line.substring(293, 295);
               String Latitude = line.substring(295, 302);
               String Longitude = line.substring(302, 309);
               String ReaderName = line.substring(309, 339);
               String mr_snap_date = line.substring(339, 347);
               String mr_snap_time = line.substring(347, 353);
               String mr_discrepancy_cd1 = line.substring(353, 355);
               String mr_discrepancy_cd2 = line.substring(355, 357);
               String mr_discrepancy_cd3 = line.substring(357, 359);
               String mr_discrepancy_cd4 = line.substring(359, 361);
               String mr_discrepancy_cd5 = line.substring(361, 363);
               String mr_discrepancy_cd6 = line.substring(363, 365);
               String mr_location_id = line.substring(365, 377);
               if (mr_snap_date.equals("        ") || mr_snap_date.equals("00000000")) {
                  mr_snap_date = null;
               }

               if (mr_snap_time.equals("      ") || mr_snap_time.equals("000000")) {
                  mr_snap_time = null;
               }

               cmdoc_doc.prt_vid_setQuery("INSERT INTO tbl_PITC_DTMR_DATA (mr_recno, mr_ref_n, mr_total_kwh_meters, mr_mdi_meter_status_1,\nmr_mdi_prs_read_1, mr_mdi_prs_cum_read_1, mr_mdi_reset_no_1, mr_kwh_meter_status_1, mr_kwh_prs_read_1,\nmr_kwh_adv_units_1, mr_kvarh_meter_status_1, mr_kvarh_prs_read_1, mr_kvarh_adv_units_1, mr_mdi_meter_status_2,\nmr_mdi_prs_read_2, mr_mdi_prs_cum_read_2, mr_mdi_reset_no_2, mr_kwh_meter_status_2, mr_kwh_prs_read_2,\nmr_kwh_adv_units_2, mr_kvarh_meter_status_2, mr_kvarh_prs_read_2, mr_kvarh_adv_units_2, mr_mdi_meter_status_3,\nmr_mdi_prs_read_3, mr_mdi_prs_cum_read_3, mr_mdi_reset_no_3, mr_kwh_meter_status_3, mr_kwh_prs_read_3,\nmr_kwh_adv_units_3, mr_kvarh_meter_status_3, mr_kvarh_prs_read_3, mr_kvarh_adv_units_3, mr_mdi_meter_status_4,\nmr_mdi_prs_read_4, mr_mdi_prs_cum_read_4, mr_mdi_reset_no_4, mr_kwh_meter_status_4, mr_kwh_prs_read_4,\nmr_kwh_adv_units_4, mr_kvarh_meter_status_4, mr_kvarh_prs_read_4, mr_kvarh_adv_units_4, mr_sub_batch, Latitude,\nLongitude, ReaderName, mr_snap_date, mr_snap_time, mr_discrepancy_cd1, mr_discrepancy_cd2, mr_discrepancy_cd3,\nmr_discrepancy_cd4, mr_discrepancy_cd5, mr_discrepancy_cd6, mr_location_id , MR_DOC_ID_REF,BILLCYC_ID_REF )\nVALUES ('" + mr_recno + "', '" + mr_ref_n + "', '" + mr_total_kwh_meters + "', '" + mr_mdi_meter_status_1 + "', '" + mr_mdi_prs_read_1 + "', '" + mr_mdi_prs_cum_read_1 + "', '" + mr_mdi_reset_no_1 + "', '" + mr_kwh_meter_status_1 + "',\n'" + mr_kwh_prs_read_1 + "', '" + mr_kwh_adv_units_1 + "', '" + mr_kvarh_meter_status_1 + "', '" + mr_kvarh_prs_read_1 + "',\n'" + mr_kvarh_adv_units_1 + "', '" + mr_mdi_meter_status_2 + "', '" + mr_mdi_prs_read_2 + "', '" + mr_mdi_prs_cum_read_2 + "',\n'" + mr_mdi_reset_no_2 + "', '" + mr_kwh_meter_status_2 + "', '" + mr_kwh_prs_read_2 + "', '" + mr_kwh_adv_units_2 + "',\n'" + mr_kvarh_meter_status_2 + "', '" + mr_kvarh_prs_read_2 + "', '" + mr_kvarh_adv_units_2 + "', '" + mr_mdi_meter_status_3 + "',\n'" + mr_mdi_prs_read_3 + "', '" + mr_mdi_prs_cum_read_3 + "', '" + mr_mdi_reset_no_3 + "', '" + mr_kwh_meter_status_3 + "',\n'" + mr_kwh_prs_read_3 + "', '" + mr_kwh_adv_units_3 + "', '" + mr_kvarh_meter_status_3 + "', '" + mr_kvarh_prs_read_3 + "',\n'" + mr_kvarh_adv_units_3 + "', '" + mr_mdi_meter_status_4 + "', '" + mr_mdi_prs_read_4 + "', '" + mr_mdi_prs_cum_read_4 + "',\n'" + mr_mdi_reset_no_4 + "', '" + mr_kwh_meter_status_4 + "', '" + mr_kwh_prs_read_4 + "', '" + mr_kwh_adv_units_4 + "',\n'" + mr_kvarh_meter_status_4 + "', '" + mr_kvarh_prs_read_4 + "', '" + mr_kvarh_adv_units_4 + "', '" + mr_sub_batch + "',\n'" + Latitude + "', '" + Longitude + "', '" + ReaderName + "', case when " + mr_snap_date + " is null then   TO_DATE(" + mr_snap_date + ", 'DDMMYYYY') else  TO_DATE('" + mr_snap_date + "', 'DDMMYYYY') end , " + mr_snap_time + ",\n'" + mr_discrepancy_cd1 + "', '" + mr_discrepancy_cd2 + "', '" + mr_discrepancy_cd3 + "', '" + mr_discrepancy_cd4 + "',\n'" + mr_discrepancy_cd5 + "', '" + mr_discrepancy_cd6 + "', '" + mr_location_id + "' , " + docid + " ," + int_billcyc_id + " )");
               if (!cmdoc_doc.pbl_bln_executeQuery()) {
                  return "Invalid Data found ";
               }
            }

            return "1";
         } catch (IOException e) {
            e.printStackTrace();
            return "File Reading Error: " + e.getMessage();
         }
      }
   }

   private int prv_int_reconcile(pbl_cls_CMDocument p_doc_userData) {
      String str_query = "";
      int int_advanceunits = -1;
      int umrmd_id = -1;
      int int_doc_type = 0;
      int int_doc_id = 0;
      int int_customerstatus = 1;
      int int_VOLTSPHASEWIRES = -1;
      double dbl_mf = (double)0.0F;
      double dbl_prs_mr = (double)-1.0F;
      double dbl_prv_mr = (double)-1.0F;
      double dbl_advanceunits = (double)-1.0F;
      int int_serious_errors = 0;
      int int_warning_errors = 0;
      int int_prv_resetno = -1;
      int int_prs_resetno = -1;
      int int_CUST_ISWAPDAEMPLOYEE = 0;
      String str_Cat = "";
      str_query = "SELECT DOC_DOCT_ID_REF, DOC_ID FROM TBL_DOC_INDEX WHERE DOC_ID = (SELECT DOC_ID FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = " + this.m_int_recID + ")";
      p_doc_userData.prt_vid_setQuery(str_query);

      try {
         int_doc_type = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
         int_doc_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
      } catch (Exception var49) {
         System.out.println("***** Error in getting document type from prv_int_reconcile()");
         return -1;
      }

      String str_table_name;
      String str_table_id_name;
      if (int_doc_type == 4) {
         str_table_name = "mr_k_tab2";
         str_table_id_name = "mr_k_tab2_id";
      } else {
         str_table_name = "mr_mdi_k_tab4";
         str_table_id_name = "mr_mdi_k_tab4_id";
      }

      System.out.println("befor while str_table_name = " + str_table_name);

      while(p_doc_userData.pbl_bln_isNextRowAvailable(str_table_name)) {
         if (str_table_name.trim().equalsIgnoreCase("mr_mdi_k_tab4")) {
            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_CAT")) {
               str_Cat = p_doc_userData.pbl_str_getData(str_table_name, "METER_CAT");
            } else {
               str_Cat = "";
            }

            System.out.println("str_Cat = " + str_Cat);
            if (str_Cat.trim().equalsIgnoreCase("0")) {
               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PREV_RESETNO")) {
                  int_prv_resetno = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "PREV_RESETNO"));
               } else {
                  int_prv_resetno = -1;
               }

               System.out.println("int_prv_resetno = " + int_prv_resetno);
               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "RESETNO")) {
                  int_prs_resetno = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "RESETNO"));
               } else {
                  int_prs_resetno = -1;
               }

               System.out.println("int_prs_resetno = " + int_prs_resetno);
            }
         }

         if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_VOLTSPHASEWIRES")) {
            int_VOLTSPHASEWIRES = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "UMRMD_VOLTSPHASEWIRES"));
         } else {
            int_VOLTSPHASEWIRES = 0;
         }

         int int_prvMonthUnits = 0;
         int int_CustomerStatus = 0;
         if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRV_MONTH_UNITS")) {
            int_prvMonthUnits = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "PRV_MONTH_UNITS"));
         } else {
            int_prvMonthUnits = 0;
         }

         if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUST_STATUS")) {
            int_CustomerStatus = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "CUST_STATUS"));
         } else {
            int_CustomerStatus = 0;
         }

         if (int_CustomerStatus != 2) {
            int int_corrMonthUnits;
            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CORRES_MONTH_UNITS")) {
               int_corrMonthUnits = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "CORRES_MONTH_UNITS"));
            } else {
               int_corrMonthUnits = 0;
            }

            int int_prs_ms;
            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_STATUS")) {
               int_prs_ms = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "METER_STATUS"));
            } else {
               int_prs_ms = 0;
            }

            int int_prv_ms;
            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRE_METER_STATUS")) {
               int_prv_ms = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "PRE_METER_STATUS"));
            } else {
               int_prv_ms = 0;
            }

            int int_m_range;
            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_RANGE")) {
               int_m_range = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "METER_RANGE"));
            } else {
               int_m_range = 0;
            }

            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UNITS_TOBE_BILLED")) {
               int int_unitstobebilled = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "UNITS_TOBE_BILLED"));
            } else {
               int int_unitstobebilled = -1;
            }

            int int_trf;
            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "TARIF")) {
               int_trf = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "TARIF"));
            } else {
               int_trf = 0;
            }

            if (p_doc_userData.pbl_bln_isColAvailable_str(str_table_name, str_table_id_name)) {
               umrmd_id = Integer.parseInt(p_doc_userData.pbl_str_getData_str(str_table_name, str_table_id_name));
            } else {
               umrmd_id = -1;
            }

            int int_custID;
            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUSTOMER_ID")) {
               int_custID = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "CUSTOMER_ID"));
            } else {
               int_custID = -1;
            }

            int int_setno;
            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_SEQ")) {
               int_setno = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "METER_SEQ"));
            } else {
               int_setno = -1;
            }

            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "MF")) {
               dbl_mf = Double.parseDouble(p_doc_userData.pbl_str_getData(str_table_name, "MF"));
            } else {
               dbl_mf = (double)1.0F;
            }

            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUST_STATUS")) {
               int_customerstatus = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "CUST_STATUS"));
            } else {
               int_customerstatus = 1;
            }

            if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUST_ISWAPDAEMPLOYEE")) {
               int_CUST_ISWAPDAEMPLOYEE = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "CUST_ISWAPDAEMPLOYEE"));
            } else {
               int_CUST_ISWAPDAEMPLOYEE = 0;
            }

            int int_category = 1;

            try {
               int_category = Integer.parseInt(str_Cat.trim());
            } catch (Exception var48) {
            }

            if (int_category == 0) {
               int_category = 3;
            }

            cls_DissconnectedCustomer obj_DissconnectedCustomer = null;
            cls_ERODissconnectedCustomer obj_ERODissconnectedCustomer = null;
            if (int_customerstatus == -2) {
               obj_DissconnectedCustomer = new cls_DissconnectedCustomer(int_custID, int_setno, int_category, int_doc_id);
               if (!obj_DissconnectedCustomer.pbl_bln_isDCODataExist()) {
                  str_query = "update " + str_table_name + " set EXCEPTIONS= '3045', ERR_DISC = 'Disconnected customer: Final MR not available' ";
                  str_query = str_query + " where " + str_table_id_name + " = " + umrmd_id + " AND MR_K_TAB1_ID = " + this.m_int_recID;
                  p_doc_userData.prt_vid_setQuery(str_query);
                  if (!p_doc_userData.pbl_bln_executeQuery()) {
                     return -1;
                  }
                  continue;
               }
            }

            if (int_customerstatus == -3) {
               obj_ERODissconnectedCustomer = new cls_ERODissconnectedCustomer(int_custID, int_setno, int_category, int_doc_id);
               if (!obj_ERODissconnectedCustomer.pbl_bln_isERODCODataExist()) {
                  str_query = "update " + str_table_name + " set EXCEPTIONS= '3046', ERR_DISC = 'Disconnected customer through ERO: Final MR not available' ";
                  str_query = str_query + " where " + str_table_id_name + " = " + umrmd_id + " AND MR_K_TAB1_ID = " + this.m_int_recID;
                  p_doc_userData.prt_vid_setQuery(str_query);
                  if (!p_doc_userData.pbl_bln_executeQuery()) {
                     return -1;
                  }
                  continue;
               }
            }

            MRChecks obj_MRChecks = null;
            MDI_MRChecks obj_MDI_MRChecks = null;
            if (int_doc_type == 4) {
               if (int_customerstatus == -2) {
                  int var78 = obj_DissconnectedCustomer.pbl_int_getU2BB();
                  int int_prs_mr = (int)obj_DissconnectedCustomer.pbl_flt_getMR();
                  int_advanceunits = (int)obj_DissconnectedCustomer.pbl_flt_getAdvanceUnits();
                  int_prs_ms = obj_DissconnectedCustomer.pbl_int_getMS();
                  str_query = "update " + str_table_name + " set UNITS_ADVANCED = " + int_advanceunits + " , EXCEPTIONS = '', UNITS_TOBE_BILLED = " + var78;
                  str_query = str_query + " where " + str_table_id_name + " = " + umrmd_id + " AND MR_K_TAB1_ID = " + this.m_int_recID;
                  p_doc_userData.prt_vid_setQuery(str_query);
                  if (!p_doc_userData.pbl_bln_executeQuery()) {
                     return -1;
                  }
                  continue;
               }

               if (int_customerstatus == -3) {
                  int var77 = obj_ERODissconnectedCustomer.pbl_int_getU2BB();
                  int int_prs_mr = (int)obj_ERODissconnectedCustomer.pbl_flt_getMR();
                  int_advanceunits = (int)obj_ERODissconnectedCustomer.pbl_flt_getAdvanceUnits();
                  int_prs_ms = obj_ERODissconnectedCustomer.pbl_int_getMS();
                  str_query = "update " + str_table_name + " set PRES_MR= " + int_prs_mr + ", UNITS_ADVANCED = " + int_advanceunits + " ,  EXCEPTIONS = '', METER_STATUS = " + int_prs_ms + " ,UNITS_TOBE_BILLED = " + var77;
                  str_query = str_query + " where " + str_table_id_name + " = " + umrmd_id + " AND MR_K_TAB1_ID = " + this.m_int_recID;
                  p_doc_userData.prt_vid_setQuery(str_query);
                  if (!p_doc_userData.pbl_bln_executeQuery()) {
                     return -1;
                  }
                  continue;
               }

               int int_prs_mr;
               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRES_MR")) {
                  int_prs_mr = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "PRES_MR"));
               } else {
                  int_prs_mr = -1;
               }

               System.out.println("int_prs_mr = " + int_prs_mr);
               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UNITS_ADVANCED")) {
                  int_advanceunits = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "UNITS_ADVANCED"));
               } else {
                  int_advanceunits = -1;
               }

               int int_prv_mr;
               if (int_prv_ms == 4 && (int_prs_ms == 0 || int_prs_ms == 3)) {
                  if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "LOCKTIMEREAD")) {
                     int_prv_mr = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "LOCKTIMEREAD"));
                  } else {
                     int_prv_mr = -1;
                  }
               } else if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRE_METER_READING")) {
                  int_prv_mr = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "PRE_METER_READING"));
               } else {
                  int_prv_mr = -1;
               }

               obj_MRChecks = new MRChecks(int_prv_ms, int_prs_ms, int_prs_mr, int_prv_mr, int_m_range, int_advanceunits, (float)dbl_mf, int_trf, int_custID, int_corrMonthUnits, int_setno, int_doc_id, int_prvMonthUnits, int_CustomerStatus, int_CUST_ISWAPDAEMPLOYEE);
            } else {
               if (int_customerstatus == -2) {
                  System.out.println("********************* test1 *************");
                  int var80 = obj_DissconnectedCustomer.pbl_int_getU2BB();
                  dbl_prs_mr = (double)obj_DissconnectedCustomer.pbl_flt_getMR();
                  dbl_advanceunits = (double)obj_DissconnectedCustomer.pbl_flt_getAdvanceUnits();
                  int_prs_ms = obj_DissconnectedCustomer.pbl_int_getMS();
                  str_query = "update " + str_table_name + " set PRES_MR= " + dbl_prs_mr + ", UNITS_ADVANCED = " + dbl_advanceunits + " ,UNITS_TOBE_BILLED = " + var80;
                  str_query = str_query + " where " + str_table_id_name + " = " + umrmd_id + " AND MR_K_TAB1_ID = " + this.m_int_recID;
                  System.out.println("********************* test21 *************");
                  p_doc_userData.prt_vid_setQuery(str_query);
                  if (!p_doc_userData.pbl_bln_executeQuery()) {
                     return -1;
                  }
                  continue;
               }

               if (int_customerstatus == -3) {
                  int var79 = obj_ERODissconnectedCustomer.pbl_int_getU2BB();
                  dbl_prs_mr = (double)obj_ERODissconnectedCustomer.pbl_flt_getMR();
                  dbl_advanceunits = (double)obj_ERODissconnectedCustomer.pbl_flt_getAdvanceUnits();
                  int_prs_ms = obj_ERODissconnectedCustomer.pbl_int_getMS();
                  str_query = "update " + str_table_name + " set PRES_MR= " + dbl_prs_mr + ", UNITS_ADVANCED = " + dbl_advanceunits + " ,METER_STATUS = " + int_prs_ms + " ,UNITS_TOBE_BILLED = " + var79;
                  str_query = str_query + " where " + str_table_id_name + " = " + umrmd_id + " AND MR_K_TAB1_ID = " + this.m_int_recID;
                  p_doc_userData.prt_vid_setQuery(str_query);
                  if (!p_doc_userData.pbl_bln_executeQuery()) {
                     return -1;
                  }
                  continue;
               }

               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRES_MR")) {
                  dbl_prs_mr = Double.parseDouble(p_doc_userData.pbl_str_getData(str_table_name, "PRES_MR"));
               } else {
                  dbl_prs_mr = (double)-1.0F;
               }

               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UNITS_ADVANCED")) {
                  dbl_advanceunits = Double.parseDouble(p_doc_userData.pbl_str_getData(str_table_name, "UNITS_ADVANCED"));
               } else {
                  dbl_advanceunits = (double)-1.0F;
               }

               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRE_METER_READING")) {
                  dbl_prv_mr = Double.parseDouble(p_doc_userData.pbl_str_getData(str_table_name, "PRE_METER_READING"));
               } else {
                  dbl_prv_mr = (double)-1.0F;
               }

               System.out.println("######## PRES_MR = " + dbl_prs_mr);
               System.out.println("######## PRV_MR  = " + dbl_prv_mr);
               if (str_Cat.trim().equalsIgnoreCase("0")) {
                  System.out.println("in mdi if-else obj_MRChecks");
                  obj_MDI_MRChecks = new MDI_MRChecks(int_prv_ms, int_prs_ms, dbl_prs_mr, dbl_prv_mr, int_m_range, dbl_advanceunits, dbl_mf, int_trf, int_custID, "3", int_prs_resetno, int_corrMonthUnits, int_setno, int_doc_id, int_VOLTSPHASEWIRES);
               } else {
                  System.out.println("in mdi else obj_MRChecks");
                  obj_MDI_MRChecks = new MDI_MRChecks(dbl_prs_mr, int_prv_ms, int_prs_ms, dbl_prv_mr, int_m_range, dbl_advanceunits, dbl_mf, int_trf, int_custID, str_Cat, int_corrMonthUnits, int_setno, int_doc_id, int_VOLTSPHASEWIRES);
               }
            }

            cls_OutCome m_obj_OutCome;
            if (int_doc_type == 4) {
               m_obj_OutCome = obj_MRChecks.pbl_cls_OC_performMRChecks();
            } else {
               m_obj_OutCome = obj_MDI_MRChecks.pbl_cls_OC_performMRChecks();
            }

            System.out.println("Outcome\n" + m_obj_OutCome.toString());
            int[] errors = m_obj_OutCome.pbl_int_getError();
            int int_i = 0;

            for(int_i = 0; int_i < errors.length && errors[int_i] != 0; ++int_i) {
            }

            if (int_i < errors.length) {
               str_Cat.trim().equalsIgnoreCase("0");
            }

            String err_disc = "";
            str_query = "update " + str_table_name + " set UNITS_TOBE_BILLED = " + m_obj_OutCome.pbl_int_getUnitsToBeBilled() + ", EXCEPTIONS= '";

            for(int i = 0; i < errors.length; ++i) {
               if (i == 0) {
                  if (errors[i] == 0) {
                     break;
                  }

                  str_query = str_query + " " + errors[i];
                  err_disc = err_disc + " " + (new TBL_MD_ERRORS()).pbl_str_getErrorDescription((new TBL_MD_ERRORS()).getErrorID(errors[i]));
                  if ((new TBL_MD_ERRORS()).getErrorCriticality((new TBL_MD_ERRORS()).getErrorID(errors[i])) == 1) {
                     ++int_serious_errors;
                  } else {
                     ++int_warning_errors;
                  }

                  if (errors[i] == 3549) {
                     break;
                  }
               } else {
                  if (errors[i] == 0) {
                     break;
                  }

                  str_query = str_query + " " + errors[i];
                  err_disc = err_disc + " " + (new TBL_MD_ERRORS()).pbl_str_getErrorDescription((new TBL_MD_ERRORS()).getErrorID(errors[i]));
                  if ((new TBL_MD_ERRORS()).getErrorCriticality((new TBL_MD_ERRORS()).getErrorID(errors[i])) == 1) {
                     ++int_serious_errors;
                  } else {
                     ++int_warning_errors;
                  }

                  if (errors[i] == 3549) {
                     break;
                  }
               }
            }

            str_query = str_query + "', ERR_DISC = '" + err_disc + "'  where " + str_table_id_name + " = " + umrmd_id + " AND MR_K_TAB1_ID = " + this.m_int_recID;
            p_doc_userData.prt_vid_setQuery(str_query);
            if (!p_doc_userData.pbl_bln_executeQuery()) {
               return -1;
            }
         }
      }

      if (str_table_name.equals("mr_mdi_k_tab4")) {
         str_query = "update mr_k_tab1 set (TOTAL_UNITS, TOTAL_KVARH, TOTAL_MDI, NO_OF_EXCEPTIONS, RECORDS_ENTERED)  = (select SUM(CASE WHEN METER_CAT =1 THEN NVL(UNITS_TOBE_BILLED,0) ELSE 0 END ),SUM(CASE WHEN METER_CAT =2 THEN NVL(UNITS_TOBE_BILLED,0) ELSE 0 END ),SUM(CASE WHEN METER_CAT =3 THEN NVL(UNITS_TOBE_BILLED,0) ELSE 0 END ),SUM(CASE WHEN NOT (exceptions is null) THEN 1 ELSE 0 END ),SUM(CASE WHEN NOT ( METER_STATUS is null and PRES_MR is null and  UNITS_ADVANCED is null) THEN 1 ELSE 0 END )  from " + str_table_name + " where mr_k_tab1_id = " + this.m_int_recID + " ) where MR_K_TAB1_ID = " + this.m_int_recID;
      } else {
         str_query = "update mr_k_tab1 set (TOTAL_UNITS, TOTAL_KVARH, TOTAL_MDI, NO_OF_EXCEPTIONS, RECORDS_ENTERED) = (select sum(UNITS_TOBE_BILLED),0,0,SUM(CASE WHEN NOT (exceptions is null) THEN 1 ELSE 0 END ),SUM(CASE WHEN NOT ( METER_STATUS is null and PRES_MR is null and  UNITS_ADVANCED is null) THEN 1 ELSE 0 END )  from " + str_table_name + " where mr_k_tab1_id = " + this.m_int_recID + " ) where MR_K_TAB1_ID = " + this.m_int_recID;
      }

      p_doc_userData.prt_vid_setQuery(str_query);
      if (!p_doc_userData.pbl_bln_executeQuery()) {
         return -1;
      } else {
         System.out.println("int_serious_errors" + int_serious_errors);
         System.out.println("int_warning_errors" + int_warning_errors);
         System.out.println("in last of reconcile");
         if (int_serious_errors > 0) {
            return 0;
         } else if (int_warning_errors > 0) {
            return 1;
         } else {
            return 2;
         }
      }
   }

   public boolean pbl_bln_reconcile(pbl_cls_CMDocument p_doc_userData) {
      int int_resutl = this.prv_int_reconcile(p_doc_userData);
      if (int_resutl == -2) {
         System.out.println("\n*********** Transaction failure *********");
         return false;
      } else if (int_resutl == -1) {
         System.out.println("\n*********** No data to reconcile *********");
         return false;
      } else if (int_resutl == 2) {
         System.out.println("\n*********** No Error All records are valid  *********");
         return true;
      } else if (int_resutl == 1) {
         System.out.println("\n*********** No Serious Error All records are valid but check warning messages *********");
         return true;
      } else {
         System.out.println("\n*********** Serious Error(s) All records are not valid please reverify them *********");
         return false;
      }
   }

   public boolean pbl_bln_canSubmitMRPreEnter(pbl_cls_CMDocument p_doc_userData) {
      System.out.println("in start of pbl_bln_canSubmitMRPreEnter()");
      int int_doc_status = 0;
      int int_doc_type = 0;
      int int_doc_id = this.prv_int_getDocumentID("mr_k_tab1");
      if (int_doc_id == -1) {
         System.out.println("Invalid document id in pbl_bln_saveMRPreEnter()");
         return false;
      } else {
         String str_query = "select DOC_DOCS_ID_REF, DOC_DOCT_ID_REF from tbl_doc_index where doc_id = " + int_doc_id;
         p_doc_userData.prt_vid_setQuery(str_query);

         try {
            int_doc_status = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
         } catch (Exception var16) {
            System.out.println("Invalid document status in pbl_bln_saveMRPreEnter()");
            return false;
         }

         try {
            int_doc_type = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
         } catch (Exception var15) {
            System.out.println("Invalid document type in pbl_bln_saveMRPreEnter()");
            return false;
         }

         if (int_doc_status != 2 && int_doc_status != 17 && int_doc_status != 5 && int_doc_status != 7) {
            System.out.println("document already submitted/finalized  pbl_bln_canSubmitMRPreEnter()");
            return false;
         } else {
            str_query = "";
            int int_CustomerID = 0;
            int int_setNo = 0;
            int int_isOverLooked = 0;
            String str_Type = "KWH";
            String str_table_name;
            if (int_doc_type == 4) {
               str_table_name = "mr_k_tab2";
               String str_record_id_name = "mr_k_tab2_id";
            } else {
               str_table_name = "mr_mdi_k_tab4";
               String str_record_id_name = "mr_mdi_k_tab4_id";
            }

            while(p_doc_userData.pbl_bln_isNextRowAvailable(str_table_name)) {
               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "ISOVERLOOKED")) {
                  int_isOverLooked = p_doc_userData.pbl_str_getData(str_table_name, "ISOVERLOOKED").equalsIgnoreCase("Y") ? 1 : 0;
               } else {
                  int_isOverLooked = 0;
               }

               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUSTOMER_ID")) {
                  int_CustomerID = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "CUSTOMER_ID"));
               } else {
                  int_CustomerID = 0;
               }

               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_SEQ")) {
                  int_setNo = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "METER_SEQ"));
               } else {
                  int_setNo = 0;
               }

               if (str_table_name.equalsIgnoreCase("mr_mdi_k_tab4")) {
                  if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_CAT")) {
                     str_Type = p_doc_userData.pbl_str_getData(str_table_name, "METER_CAT");
                  } else {
                     str_Type = "KWH";
                  }
               }

               new StringTokenizer("");
               StringTokenizer strtkz_Errors;
               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "EXCEPTIONS")) {
                  strtkz_Errors = new StringTokenizer(p_doc_userData.pbl_str_getData(str_table_name, "EXCEPTIONS"));
               } else {
                  strtkz_Errors = new StringTokenizer("");
               }

               TBL_MD_ERRORS obj_MRErrors = new TBL_MD_ERRORS();

               while(strtkz_Errors.hasMoreTokens()) {
                  int int_ErrorCode = Integer.parseInt(strtkz_Errors.nextToken());
                  if (int_isOverLooked == 0 && obj_MRErrors.getErrorCriticality(int_ErrorCode) != 2) {
                     System.out.println("******* Record not overlooked which contain error/exception");
                     this.m_ErrorString = "Error not Overlooked for:\nCustomerID = " + int_CustomerID + "\nSet No. = " + int_setNo + "\nMeter Type = " + str_Type;
                     return false;
                  }

                  if (obj_MRErrors.getErrorCriticality(int_ErrorCode) == 1) {
                     this.m_ErrorString = "Error in record:\nCustomerID = " + int_CustomerID + "\nSet No. = " + int_setNo + "\nMeter Type = " + str_Type;
                     return false;
                  }
               }
            }

            return true;
         }
      }
   }

   private int prv_int_getDocumentID(String p_str_tableName) {
      pbl_cls_CMDocument doc_userData = new pbl_cls_CMDocument();
      int int_doc_id = -1;
      int int_batch_no = -1;
      int int_subdiv = -1;
      String str_doc_type = "";
      String str_query = "Select DOC_ID from " + p_str_tableName + " where " + p_str_tableName + "_id = " + this.m_int_recID;
      doc_userData.prt_vid_setQuery(str_query);

      try {
         int_doc_id = Integer.parseInt(doc_userData.pbl_bln_executeQuery(1));
         return int_doc_id;
      } catch (Exception var9) {
         System.out.println("prv_int_getDocumentID()----> Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
         return -1;
      }
   }

   private int prv_int_getDocumentID(String p_str_tableName, String p_str_colName, int p_int_recordID) {
      pbl_cls_CMDocument doc_userData = new pbl_cls_CMDocument();
      int int_batch_no = -1;
      int int_subdiv = -1;
      String str_doc_type = "";
      String str_query = "";
      if (p_str_colName.equalsIgnoreCase("mr_pe_id")) {
         str_query = "Select   DOC_ID from " + p_str_tableName + " where " + p_str_colName + " =  " + p_int_recordID;
      }

      System.out.println("in doucument **********************************************\n" + str_query);
      System.out.println("str_query = " + str_query);
      doc_userData.prt_vid_setQuery(str_query);

      int int_doc_id;
      try {
         int_doc_id = Integer.parseInt(doc_userData.pbl_bln_executeQuery(1));
         System.out.println("docID after casting ");
      } catch (Exception var11) {
         System.out.println("prv_int_getDocumentID()----> Document id of current month not exist");
         return -1;
      }

      System.out.println("docID returning = " + int_doc_id);
      return int_doc_id;
   }

   private boolean prv_bln_updateMRDetail(pbl_cls_CMDocument p_doc_userData) {
      int int_doc_type = 0;
      int int_doc_id = this.prv_int_getDocumentID("mr_k_tab1");
      if (int_doc_id == -1) {
         System.out.println("Invalid document id in prv_bln_updateMRDetail()");
         return false;
      } else {
         long int_umrmd_umrd_id_ref = 0L;
         String str_query = "select doc_doct_id_ref from tbl_doc_index where doc_id = " + int_doc_id;
         p_doc_userData.prt_vid_setQuery(str_query);

         try {
            int_doc_type = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
         } catch (Exception var20) {
            System.out.println("***** Invalid Document Type ");
            return false;
         }

         String str_table_name;
         if (int_doc_type == 4) {
            str_table_name = "mr_k_tab21";
            String str_table_id_name = "mr_k_tab2_id";
         } else {
            str_table_name = "mr_mdi_k_tab41";
            String str_table_id_name = "mr_mdi_k_tab4_id";
         }

         if (!p_doc_userData.pbl_bln_StartTransaction()) {
            System.out.println("Transaction not started.------>prv_bln_updateMRDetail()");
            return false;
         } else {
            String str_newtable = "";
            if (int_doc_type == 4) {
               str_newtable = " SELECT UMRD_ID,UMRD_CUST_ID_REF,  SUM(CASE WHEN UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED END) TOT_KWH_UNITS,  SUM(CASE WHEN UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED END) TOT_KVARH_UNITS,  MAX(CASE WHEN UMRMD_METERCATEGORY = 3 THEN UMRMD_UNITSTOBEBILLED END) TOT_MDI_UNITS  FROM TBL_MRDETAIL    INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID  INNER JOIN TBL_DOC_INDEX ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION  WHERE UMRD_DOC_ID_REF = " + int_doc_id + " GROUP BY UMRD_ID,UMRD_CUST_ID_REF  ";
            } else {
               str_newtable = " SELECT \tUMRD_ID,UMRD_CUST_ID_REF, \n SUM(CASE WHEN UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) TOT_KWH_UNITS, \n SUM(CASE WHEN UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) TOT_KVARH_UNITS, \n MAX(CASE WHEN UMRMD_METERCATEGORY = 3 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) TOT_MDI_UNITS \n FROM TBL_MRDETAIL \n INNER JOIN TBL_DOC_INDEX ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n INNER JOIN TBL_MD_TARIFFS ON TRF_ID = UMRD_TRF_ID_REF \n WHERE UMRD_DOC_ID_REF = " + int_doc_id + " \n" + " GROUP BY UMRD_ID,UMRD_CUST_ID_REF";
            }

            p_doc_userData.pbl_bln_addNewTable(str_table_name, str_newtable);

            while(p_doc_userData.pbl_bln_isNextRowAvailable(str_table_name)) {
               long int_umrdID = 0L;
               int int_UNITSTOBEBILLED;
               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "TOT_KWH_UNITS")) {
                  int_UNITSTOBEBILLED = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "TOT_KWH_UNITS"));
               } else {
                  int_UNITSTOBEBILLED = 0;
               }

               int int_tot_kvarh_units;
               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "TOT_KVARH_UNITS")) {
                  int_tot_kvarh_units = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name, "TOT_KVARH_UNITS"));
               } else {
                  int_tot_kvarh_units = 0;
               }

               double dbl_mdi_units;
               if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "TOT_MDI_UNITS")) {
                  dbl_mdi_units = Double.parseDouble(p_doc_userData.pbl_str_getData(str_table_name, "TOT_MDI_UNITS"));
               } else {
                  dbl_mdi_units = (double)0.0F;
               }

               if (p_doc_userData.pbl_bln_isColAvailable_str(str_table_name, "UMRD_ID")) {
                  int_umrdID = Long.parseLong(p_doc_userData.pbl_str_getData_str(str_table_name, "UMRD_ID"));
               } else {
                  int_umrdID = -1L;
               }

               if (int_umrdID != -1L) {
                  str_query = "UPDATE TBL_MRDETAIL SET UMRD_KVARH_TOTAL_UNITS = " + int_tot_kvarh_units + ",UMRD_MDI_TOTAL_UNITS = " + dbl_mdi_units + ", UMRD_UNITSTOBEBILLED =" + int_UNITSTOBEBILLED + "  where UMRD_ID = " + int_umrdID;
                  if (!this.prv_bln_addTransaction(p_doc_userData, str_query)) {
                     System.out.println("******** Error in qury = " + str_query);
                     return false;
                  }
               }
            }

            str_query = "update tbl_doc_index set DOC_DOCS_ID_REF = 3 where doc_id = " + int_doc_id;
            if (!this.prv_bln_addTransaction(p_doc_userData, str_query)) {
               System.out.println("******** Error in qury = " + str_query);
               return false;
            } else {
               str_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
               str_query = str_query + int_doc_id + " , sysdate, " + this.m_int_UserID + "," + this.m_int_OU_ID + ",(select DOC_CURRENTVERSION  from tbl_doc_index where DOC_ID =  " + int_doc_id + " ),'Submitted for authorization',3,3)";
               if (!this.prv_bln_addTransaction(p_doc_userData, str_query)) {
                  System.out.println("******** Error in qury = " + str_query);
                  return false;
               } else {
                  str_query = "delete from mr_k_tab1 where mr_k_tab1_id = " + this.m_int_recID;
                  if (!this.prv_bln_addTransaction(p_doc_userData, str_query)) {
                     System.out.println("******** Error in qury = " + str_query);
                     return false;
                  } else {
                     str_query = "delete from mr_k_tab2 where mr_k_tab1_id = " + this.m_int_recID;
                     if (!this.prv_bln_addTransaction(p_doc_userData, str_query)) {
                        System.out.println("******** Error in qury = " + str_query);
                        return false;
                     } else {
                        str_query = "delete from mr_mdi_k_tab4 where mr_k_tab1_id = " + this.m_int_recID;
                        if (!this.prv_bln_addTransaction(p_doc_userData, str_query)) {
                           System.out.println("******** Error in qury = " + str_query);
                           return false;
                        } else if (p_doc_userData.pbl_bln_CommitTransaction()) {
                           System.out.println("CommitTransaction");
                           return true;
                        } else if (p_doc_userData.pbl_bln_RollbackTransaction()) {
                           System.out.println("RollbackTransaction");
                           return false;
                        } else {
                           System.out.println("RollbackTransaction failure");
                           return false;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean prv_bln_UpdateBillingDocument(pbl_cls_CMDocument p_doc_userData, int p_int_doc_id, int p_int_batchno, int p_int_subdivno) {
      String str_query = "select doc_doct_id_ref from tbl_doc_index where doc_id = " + p_int_doc_id;
      p_doc_userData.prt_vid_setQuery(str_query);
      int int_doc_type_id_ref = -1;

      try {
         int_doc_type_id_ref = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
      } catch (Exception e) {
         System.out.println("****** Erroor in query = " + str_query);
         e.printStackTrace();
         return false;
      }

      if (int_doc_type_id_ref == 4) {
         return this.prv_bln_changeBillingDocumentStatus(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, int_doc_type_id_ref);
      } else {
         if (int_doc_type_id_ref == 5) {
            if (this.prv_bln_isOtherTypeDocumentAlreadyPosted(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, 6)) {
               return this.prv_bln_changeBillingDocumentStatus(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, int_doc_type_id_ref);
            }

            System.out.println("******** Type 6 Document is still not posted ");
         } else {
            if (int_doc_type_id_ref != 6) {
               System.out.println("******* invalid doc_type int_doc_type_id_ref = " + int_doc_type_id_ref);
               return false;
            }

            if (this.prv_bln_isOtherTypeDocumentAlreadyPosted(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, 5)) {
               return this.prv_bln_changeBillingDocumentStatus(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, int_doc_type_id_ref);
            }

            System.out.println("******** Type 5 Document is still not posted ");
         }

         return true;
      }
   }

   private boolean prv_bln_isOtherTypeDocumentAlreadyPosted(pbl_cls_CMDocument p_doc_userData, int p_int_doc_id, int p_int_batchno, int p_int_subdivno, int p_int_typetocheck) {
      System.out.println("***** in start of prv_bln_isOtherTypeDocumentAlreadyPosted");
      String str_query = "";
      int int_doc_id = 0;
      str_query = "select doc_id from tbl_doc_index inner join tbl_doc_entities on doc_id = doce_doc_id_ref where DOCE_CUST_ID_REF = 0 AND doc_doct_id_ref = " + p_int_typetocheck + " and doce_b_id_ref = (select b_id from tbl_md_batches where b_no = " + p_int_batchno + ") and doce_ou_id_ref = (select ou_id from tbl_md_operationunits where ou_code = " + p_int_subdivno + ") and doc_billcyc_id_ref = (select doc_billcyc_id_ref from tbl_doc_index where doc_id = " + p_int_doc_id + ")";

      try {
         p_doc_userData.prt_vid_setQuery(str_query);
         int_doc_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
      } catch (Exception e) {
         e.printStackTrace();
         System.out.println("******* Document not exist for type = " + p_int_typetocheck);
         return true;
      }

      int int_doc_status = 0;
      str_query = "select doc_docs_id_ref from tbl_doc_index where doc_id = " + int_doc_id;

      try {
         p_doc_userData.prt_vid_setQuery(str_query);
         int_doc_status = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
      } catch (Exception e) {
         e.printStackTrace();
         System.out.println("******* Document status is invalid for type = " + p_int_typetocheck);
         return false;
      }

      return int_doc_status == 6;
   }

   private boolean prv_bln_changeBillingDocumentStatus(pbl_cls_CMDocument p_doc_userData, int p_int_doc_id, int p_int_batchno, int p_int_subdivno, int p_int_type) {
      String str_query = "";
      int int_billingdoc_id = 0;
      if (p_int_type == 4) {
         str_query = "select doc_id from tbl_doc_index inner join tbl_doc_entities on doc_id = doce_doc_id_ref where DOCE_CUST_ID_REF = 0 AND doc_doct_id_ref = 43 and doce_b_id_ref = (select b_id from tbl_md_batches where b_no = " + p_int_batchno + ") and doce_ou_id_ref = (select ou_id from tbl_md_operationunits where ou_code = " + p_int_subdivno + ") and doc_billcyc_id_ref = (select doc_billcyc_id_ref from tbl_doc_index where doc_id = " + p_int_doc_id + ")";
      } else {
         str_query = "select doc_id from tbl_doc_index inner join tbl_doc_entities on doc_id = doce_doc_id_ref where DOCE_CUST_ID_REF = 0 AND doc_doct_id_ref = 44 and doce_b_id_ref = (select b_id from tbl_md_batches where b_no = " + p_int_batchno + ") and doce_ou_id_ref = (select ou_id from tbl_md_operationunits where ou_code = " + p_int_subdivno + ") and doc_billcyc_id_ref = (select doc_billcyc_id_ref from tbl_doc_index where doc_id = " + p_int_doc_id + ")";
      }

      try {
         p_doc_userData.prt_vid_setQuery(str_query);
         int_billingdoc_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
      } catch (Exception e) {
         System.out.println("********* Error in getting Billing Document ");
         e.printStackTrace();
         return false;
      }

      str_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
      str_query = str_query + int_billingdoc_id + " , sysdate, " + this.m_int_UserID + "," + this.m_int_OU_ID + ",0,'Document Ready For Billing',40,40)";
      if (!this.prv_bln_addTransaction(p_doc_userData, str_query)) {
         System.out.println("******** Error in qury = " + str_query);
         return false;
      } else {
         str_query = "update tbl_doc_index set doc_docs_id_ref = 40 where doc_id = " + int_billingdoc_id;
         if (!this.prv_bln_addTransaction(p_doc_userData, str_query)) {
            System.out.println("******** Error in qury = " + str_query);
            return false;
         } else {
            return true;
         }
      }
   }

   public boolean pbl_bln_allowMREditing(pbl_cls_CMDocument p_doc_userData) {
      int int_doc_id = -1;
      int int_doc_status = -1;
      int int_batch_no = -1;
      int int_subdiv = -1;
      String str_doc_type = "";
      String str_query = "";

      while(p_doc_userData.pbl_bln_isNextRowAvailable("mr_cp_tab2")) {
         System.out.println("in while ");
         if (p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0) == 'y' || p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0) == 'Y') {
            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "BATCHNO")) {
               int_batch_no = Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2", "BATCHNO"));
            } else {
               int_batch_no = -1;
            }

            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "SUBDIV")) {
               int_subdiv = Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2", "SUBDIV"));
            } else {
               int_subdiv = -1;
            }

            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "TYPE")) {
               str_doc_type = p_doc_userData.pbl_str_getData("mr_cp_tab2", "TYPE");
            } else {
               str_doc_type = "";
            }

            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "DOC_ID")) {
               int_doc_id = Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2", "DOC_ID"));
            } else {
               int_doc_id = -1;
            }

            if (int_doc_id == -1) {
               System.out.println("document id invalid ");
            } else {
               str_query = "SELECT DOC_DOCS_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = " + int_doc_id;
               p_doc_userData.prt_vid_setQuery(str_query);

               try {
                  int_doc_status = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
               } catch (Exception var9) {
                  System.out.println("pbl_vid_editingallowed()---->Document status of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               System.out.println("***** int_doc_status = " + int_doc_status);
               if (int_doc_status != 3) {
                  System.out.println("Document current status is not valid for editing allowed");
                  return false;
               }

               if (!this.prv_bln_prepareDataForAllowEdit(int_doc_id)) {
                  System.out.println("******* Failure status is not updated agaist document id = " + int_doc_id);
                  return false;
               }

               System.out.println("******* Status is updated agaist document id = " + int_doc_id);
            }
         }
      }

      return true;
   }

   private boolean prv_bln_prepareDataForAllowEdit(int p_int_doc_id) {
      pbl_cls_CMDocument userDoc = new pbl_cls_CMDocument();
      String str_query = "";
      int int_doc_currentversion = 0;
      str_query = "SELECT DOC_CURRENTVERSION + 1 FROM TBL_DOC_INDEX WHERE DOC_ID = " + p_int_doc_id;

      try {
         userDoc.prt_vid_setQuery(str_query);
         int_doc_currentversion = Integer.parseInt(userDoc.pbl_bln_executeQuery(1));
      } catch (Exception var9) {
         System.out.println("***** Error in getting DOC_CURRENTVERSION ");
         return false;
      }

      str_query = "SELECT * FROM TBL_MRDETAIL WHERE UMRD_DOC_ID_REF = " + p_int_doc_id + " AND UMRD_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = " + p_int_doc_id + ")";
      if (!userDoc.pbl_bln_addNewTable("TBL_MRDETAIL", str_query)) {
         System.out.println("**** Error in adding TBL_MRDETAIL table");
         return false;
      } else if (!userDoc.pbl_bln_StartTransaction()) {
         System.out.println("Transaction not started.------>prv_bln_prepareDataForAllowEdit()");
         return false;
      } else {
         str_query = " INSERT INTO TBL_MRMASTER (  UMRM_CONNCATEGORY,  UMRM_VERSION,  UMRM_DOC_ID_REF,  UMRM_NOOFMRRECORDS,  UMRM_MRRECORDSENTERED,  UMRM_NOOFEXCEPTIONS,  UMRM_TOTALUNITS )  SELECT   UMRM_CONNCATEGORY, " + int_doc_currentversion + " , " + " UMRM_DOC_ID_REF, " + " UMRM_NOOFMRRECORDS, " + " UMRM_MRRECORDSENTERED, " + " UMRM_NOOFEXCEPTIONS, " + " UMRM_TOTALUNITS  " + " FROM TBL_MRMASTER WHERE UMRM_DOC_ID_REF = " + p_int_doc_id + " AND UMRM_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = " + p_int_doc_id + " ) ";
         if (!this.prv_bln_addTransaction(userDoc, str_query)) {
            System.out.println("******** Error in qury = " + str_query);
            return false;
         } else {
            while(userDoc.pbl_bln_isNextRowAvailable("TBL_MRDETAIL")) {
               long int_umrd_id = 0L;
               str_query = "SELECT UMRD_ID.NEXTVAL FROM DUAL";

               try {
                  ResultSet rs = pbl_cls_DBChecks.pbl_stc_rst_executeQuery(str_query);
                  if (rs.next()) {
                     int_umrd_id = rs.getLong(1);
                  }
               } catch (Exception e1) {
                  System.out.println("Exception @ Submit DCO ()....");
                  e1.printStackTrace();
               }

               str_query = "INSERT INTO TBL_MRDETAIL (  UMRD_ID,  UMRD_CUST_ID_REF,  UMRD_CONSUMERNO,  UMRD_TOTALNOOFSETS,  UMRD_UNITSTOBEBILLED,  UMRD_REMARKS,  UMRD_TRF_ID_REF,  UMRD_LOAD,  UMRD_CUSTOMERSTATUS,  UMRD_DOC_ID_REF,  UMRD_VERSION  )  VALUES( " + int_umrd_id + " , " + userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_CUST_ID_REF") + " , " + userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_CONSUMERNO") + " , " + userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_TOTALNOOFSETS") + " , " + userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_UNITSTOBEBILLED") + " , " + "'" + userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_REMARKS") + "' , " + userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_TRF_ID_REF") + " , " + userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_LOAD") + " , " + userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_CUSTOMERSTATUS") + " , " + userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_DOC_ID_REF") + " , " + int_doc_currentversion + " )";
               if (!this.prv_bln_addTransaction(userDoc, str_query)) {
                  System.out.println("******** Error in qury = " + str_query);
                  return false;
               }

               str_query = " INSERT INTO TBL_MRMETERDETAIL (  UMRMD_ID,  UMRMD_SETNO,  UMRMD_METERCATEGORY,  UMRMD_PRESENTREADING,  UMRMD_METERSTATUS,  UMRMD_RESETNO,  UMRMD_UNITSADJUSTED,  UMRMD_UNITSADVANCED,  UMRMD_MULTIPLYINGFACTOR,  UMRMD_CONSUMPTIONCODE,  UMRMD_UMRD_ID_REF,  UMRMD_UNITSADJUSTMENTREASON,  UMRMD_F_ID_REF,  UMRMD_UNITSTOBEBILLED,  UMRMD_CMD_METER_ID_REF,UMRMD_ISOVERLOOKED,UMRMD_PREVIOUSREADING,UMRMD_PREVOUSMETERSTATUS,UMRMD_METERNUBER,UMRMD_VOLTSPHASEWIRES,UMRMD_CORRESPONDINGMONTHUNITS,UMRMD_PREVIOUSMONTHUNITS,UMRMD_METERRANGE,UMRMD_LOCKTIMEREAD,UMRMD_DEFECTIVEAGE, UMRMD_PREVIOUS_RESETNO,UMRMD_RECORD_LOCKED)  SELECT   UMRMD_ID.NEXTVAL,  UMRMD_SETNO,  UMRMD_METERCATEGORY,  UMRMD_PRESENTREADING,  UMRMD_METERSTATUS,  UMRMD_RESETNO,  UMRMD_UNITSADJUSTED,  UMRMD_UNITSADVANCED,  UMRMD_MULTIPLYINGFACTOR,  UMRMD_CONSUMPTIONCODE, " + int_umrd_id + " , " + " UMRMD_UNITSADJUSTMENTREASON, " + " UMRMD_F_ID_REF, " + " UMRMD_UNITSTOBEBILLED, " + " UMRMD_CMD_METER_ID_REF,UMRMD_ISOVERLOOKED,UMRMD_PREVIOUSREADING,UMRMD_PREVOUSMETERSTATUS,UMRMD_METERNUBER,UMRMD_VOLTSPHASEWIRES,UMRMD_CORRESPONDINGMONTHUNITS,UMRMD_PREVIOUSMONTHUNITS,UMRMD_METERRANGE,UMRMD_LOCKTIMEREAD,UMRMD_DEFECTIVEAGE,UMRMD_PREVIOUS_RESETNO,UMRMD_RECORD_LOCKED " + " FROM TBL_MRMETERDETAIL  WHERE UMRMD_UMRD_ID_REF = " + userDoc.pbl_str_getData_str("TBL_MRDETAIL", "UMRD_ID");
               if (!this.prv_bln_addTransaction(userDoc, str_query)) {
                  System.out.println("******** Error in qury = " + str_query);
                  return false;
               }
            }

            str_query = "SELECT DOC_DOCS_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = " + p_int_doc_id;

            try {
               userDoc.prt_vid_setQuery(str_query);
               if (Integer.parseInt(userDoc.pbl_bln_executeQuery(1)) != 3) {
                  userDoc.pbl_bln_RollbackTransaction();
                  System.out.println("RollbackTransaction");
                  return false;
               }
            } catch (Exception var10) {
               System.out.println("***** Error in getting DOC_DOCS_ID_REF ");
               userDoc.pbl_bln_RollbackTransaction();
               return false;
            }

            str_query = "UPDATE TBL_DOC_INDEX SET DOC_DOCS_ID_REF = 7, DOC_CURRENTVERSION = " + int_doc_currentversion + " WHERE DOC_ID = " + p_int_doc_id;
            if (!this.prv_bln_addTransaction(userDoc, str_query)) {
               System.out.println("******** Error in qury = " + str_query);
               return false;
            } else {
               str_query = "INSERT INTO TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES ( ";
               str_query = str_query + p_int_doc_id + " , SYSDATE, " + this.m_int_UserID + "," + this.m_int_OU_ID + "," + int_doc_currentversion + " ,'Editing Allowed',7,7)";
               if (!this.prv_bln_addTransaction(userDoc, str_query)) {
                  System.out.println("******** Error in qury = " + str_query);
                  return false;
               } else if (userDoc.pbl_bln_CommitTransaction()) {
                  System.out.println("CommitTransaction");
                  return true;
               } else if (userDoc.pbl_bln_RollbackTransaction()) {
                  System.out.println("RollbackTransaction");
                  return false;
               } else {
                  System.out.println("RollbackTransaction failure");
                  return false;
               }
            }
         }
      }
   }

   private boolean prv_bln_ViewDetail_KeyPunch(pbl_cls_CMDocument p_doc_userData, String p_str_tab1, String p_str_tab4, String p_str_tab3) {
      System.out.println(" mr_cp_tab2 Starting here ********** 1 ");
      int int_doc_id = -1;
      int int_doc_status = 0;
      int int_doc_type = 0;
      int int_batch_no = -1;
      int int_subdiv = -1;
      int billcyc_id_ref = 0;
      String str_doc_type = "";

      while(p_doc_userData.pbl_bln_isNextRowAvailable("mr_cp_tab2")) {
         System.out.println(" mr_cp_tab2 Starting here ********** 2");
         if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "ISSELECTED_DT") && (p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED_DT").charAt(0) == 'y' || p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED_DT").charAt(0) == 'Y')) {
            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "BATCHNO")) {
               int_batch_no = Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2", "BATCHNO"));
            } else {
               int_batch_no = -1;
            }

            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "SUBDIV")) {
               int_subdiv = Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2", "SUBDIV"));
            } else {
               int_subdiv = -1;
            }

            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "TYPE")) {
               str_doc_type = p_doc_userData.pbl_str_getData("mr_cp_tab2", "TYPE");
            } else {
               str_doc_type = "";
            }

            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "DOC_ID")) {
               int_doc_id = Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2", "DOC_ID"));
            } else {
               int_doc_id = -1;
            }
            break;
         }
      }

      if (int_batch_no == -1 && int_subdiv == -1) {
         System.out.println(" ********  batch = " + int_batch_no + "  subdiv = " + int_subdiv);
         System.out.println("prv_bln_ViewDetail_KeyPunch()----> check problem here ");
         System.out.println("prv_bln_ViewDetail_KeyPunch()----> No row is selected in mr_cp_tab2");
         return false;
      } else {
         try {
            String str_query = "select doc_docs_id_ref, doc_doct_id_ref,doc_billcyc_id_ref from  tbl_doc_index where doc_id = " + int_doc_id;
            p_doc_userData.prt_vid_setQuery(str_query);

            try {
               int_doc_status = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
            } catch (Exception var33) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            try {
               int_doc_type = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
            } catch (Exception var32) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            try {
               billcyc_id_ref = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(3));
            } catch (Exception var31) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            System.out.println(str_query);
            str_query = "select billcyc_month as month from tbl_md_billingcycles where billcyc_id=(select doc_billcyc_id_ref from tbl_doc_index where doc_id=" + int_doc_id + ") ";
            p_doc_userData.prt_vid_setQuery(str_query);
            String billing_cycle = p_doc_userData.pbl_bln_executeQuery(1);
            if (billing_cycle == "") {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->current month date not exist");
               return false;
            } else {
               int int_records = 0;
               int int_records_entered = 0;
               int int_exp = 0;
               int int_total_units = 0;
               int int_total_kvarh = 0;
               int int_total_mdi = 0;
               str_query = "SELECT UDTMRM_NOOFMRRECORDS,UDTMRM_MRRECORDSENTERED,UDTMRM_NOOFEXCEPTIONS,UDTMRM_TOTALUNITS,NVL(UDTMRM_TOTALMDI ,0) UDTMRM_TOTALMDI, NVL(UDTMRM_TOTALKVARH ,0) UDTMRM_TOTALKVARH FROM TBL_DT_MRMASTER WHERE UDTMRM_DOC_ID_REF=" + int_doc_id + " AND UDTMRM_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = " + int_doc_id + ") ";
               p_doc_userData.prt_vid_setQuery(str_query);

               try {
                  int_records = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
               } catch (Exception var30) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_records_entered = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
               } catch (Exception var29) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_exp = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(3));
               } catch (Exception var28) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_total_units = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(4));
               } catch (Exception var27) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_total_mdi = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(5));
               } catch (Exception var26) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_total_kvarh = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(6));
               } catch (Exception var25) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               str_query = "select billcyc_month as month from tbl_md_billingcycles where billcyc_id=(select doc_billcyc_id_ref from tbl_doc_index where doc_id=" + int_doc_id + ") ";
               p_doc_userData.prt_vid_setQuery(str_query);
               billing_cycle = p_doc_userData.pbl_bln_executeQuery(1);
               if (billing_cycle == "") {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->current month date not exist");
                  return false;
               } else {
                  int int_tab1_id = 0;
                  if (p_str_tab1.equalsIgnoreCase("MR_K_TAB1")) {
                     p_doc_userData.prt_vid_setQuery("SELECT MR_K_TAB1_ID.NEXTVAL FROM DUAL");

                     try {
                        this.m_int_parentLink = int_tab1_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
                     } catch (Exception var24) {
                        System.out.println("**** Error in getting MR_K_TAB1_ID sequence nexval ");
                        return false;
                     }
                  }

                  str_query = "delete from " + p_str_tab4 + " where " + p_str_tab1 + "_ID = " + int_tab1_id;
                  p_doc_userData.prt_vid_setQuery(str_query);
                  if (!p_doc_userData.pbl_bln_executeQuery()) {
                     return false;
                  } else {
                     System.out.println("88888888888888888888888888888");
                     str_query = "delete from " + p_str_tab4 + " where " + p_str_tab1 + "_ID = " + this.m_int_recID;
                     p_doc_userData.prt_vid_setQuery(str_query);
                     if (!p_doc_userData.pbl_bln_executeQuery()) {
                        return false;
                     } else {
                        str_query = "delete from " + p_str_tab3 + " where " + p_str_tab1 + "_ID = " + int_tab1_id;
                        p_doc_userData.prt_vid_setQuery(str_query);
                        if (!p_doc_userData.pbl_bln_executeQuery()) {
                           return false;
                        } else {
                           str_query = "insert into  " + p_str_tab3 + " (MR_K_TAB1_ID, SHOW_EXCEPTIONS_ONLY, SUBMIT, SAVE, PRINT, " + "RECONCILE, DT_MR_K_TAB3_ID, ISACTIVE ,  CREATED,  CREATEDBY,  UPDATED,  UPDATEDBY, " + " AD_CLIENT_ID,  AD_ORG_ID, IMPORT ) ";
                           str_query = str_query + "values(" + int_tab1_id + ",'N', '','','','',MR_K_TAB3_ID.NEXTVAL, " + "'Y', sysdate, 0, sysdate, 0, 0, 0," + " 'N' )";
                           p_doc_userData.prt_vid_setQuery(str_query);
                           if (!p_doc_userData.pbl_bln_executeQuery()) {
                              return false;
                           } else {
                              str_query = "insert into  " + p_str_tab1 + " ( BILLING_CYCLE, BATCHNO, SUBDIV , TYPE, ISACTIVE, CREATED, CREATEDBY, " + " UPDATED, UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,NO_OF_RECORDS,RECORDS_ENTERED,NO_OF_EXCEPTIONS," + " TOTAL_UNITS,TOTAL_MDI,TOTAL_KVARH, DOC_ID, " + p_str_tab1 + "_ID,ACR_DOC_ID_REF) ";
                              str_query = str_query + "values(to_char(to_date('" + billing_cycle + "','yyyy-mm-dd'),'Month yyyy')," + int_batch_no + ", " + int_subdiv + "," + " '" + str_doc_type + "','Y',sysdate,0,sysdate,0,0,0," + int_records + "," + int_records_entered + "," + int_exp + "," + int_total_units + " , " + int_total_mdi + ", " + int_total_kvarh + ", " + int_doc_id + ", " + int_tab1_id + "," + int_doc_id + ")";
                              p_doc_userData.prt_vid_setQuery(str_query);
                              if (!p_doc_userData.pbl_bln_executeQuery()) {
                                 return false;
                              } else {
                                 String str_query1 = "";
                                 if (int_doc_type == 155) {
                                    str_query = " INSERT INTO lescoprod.dt_mr_mdi_k_tab4 ( \n FEEDER, \n TRANSFORMER_ID, \n REF_NO, \n MF, \n METER_SEQ, \n METER_CAT, \n METER_RANGE, \n PRE_METER_STATUS, \n PRE_METER_READING, \n CORRES_MONTH_UNITS, \n METER_STATUS, \n PRES_MR, \n UNITS_ADVANCED, \n UNITS_TOBE_BILLED, \n ISACTIVE, \n CREATED, \n CREATEDBY, \n updated, \n UPDATEDBY, \n AD_CLIENT_ID, \n AD_ORG_ID, \n DT_MR_MDI_K_TAB4_ID, \n RESETNO, \n PREV_RESETNO, \n MR_K_TAB1_ID, \n ISOVERLOOKED, \n REC_ID, \n PRV_MONTH_UNITS , DT_STATUS, DT_METERTYPE \n )  \n select lpad(f_code,6,0) , DT_id ,  \n LPAD( DT_B_ID_REF,2,0)||'-'||ou_code||'-'||LPAD(DT_CONSUMERNO,7,0) as refNo , \n UDTMRMD_MULTIPLYINGFACTOR , UDTMRMD_SETNO ,  case when UDTMRMD_METERCATEGORY = 3 then 0 else UDTMRMD_METERCATEGORY end , UDTMRMD_METERRANGE, \n UDTMRMD_PREVOUSMETERSTATUS , \n UDTMRMD_PREVIOUSREADING  , UDTMRMD_CORRESPONDINGMONTHUNIT , \n CASE WHEN UDTMRMD_METERSTATUS = 0 THEN '' ELSE to_char(UDTMRMD_METERSTATUS) END as MSTATUS , \n UDTMRMD_presentreading , UDTMRMD_UNITSADVANCED ,UDTMRMD_UNITSTOBEBILLED ,  \n 'Y' ,sysdate,0,sysdate,0,0,0 , \n UDTMRMD_ID ,UDTMRMD_RESETNO , UDTMRMD_PREVIOUS_RESETNO, \n " + int_tab1_id + ", \n" + " CASE WHEN UDTMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END , \n" + " SEQ_DT_TAB4_REC_ID.NEXTVAL,UDTMRMD_PREVIOUSMONTHUNITS , dt_status , " + "  CASE WHEN NVL(DT_AMI_FLAG,0) = 1 then 'AMI'   WHEN NVL(DT_AMI_FLAG,0) = 2 THEN 'MDM' WHEN NVL(DT_AMI_FLAG,0) = 3 THEN 'Mute MDM' WHEN NVL(DT_AMI_FLAG,0) = 5 THEN 'APMS' WHEN NVL(DT_AMI_FLAG,0) = 6 THEN 'MUTE APMS' ELSE NULL END AS CUST_TYPE \n" + " from  tbl_doc_index  \n" + "  INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0  and doce_b_id_ref = " + int_batch_no + " \n" + " inner join tbl_md_operationunits on ou_id = DOCE_ou_id_ref and ou_code  = " + int_subdiv + "  \n" + "  inner join tbl_dt_mrdetail on doc_id = udtmrd_doc_id_ref and UDTMRD_VERSION = DOC_CURRENTVERSION and UDTMRD_doc_id_ref = " + int_doc_id + "  \n" + " inner join tbl_dt_mrmeterdetail on UDTMRD_ID= udtmrmd_udtmrd_id_ref  \n" + " inner join LESCOPROD.tbl_md_disttransformers on dt_id = udtmrd_dt_id_ref \n" + " inner join tbl_md_feeders  on  UDTMRMD_F_ID_REF = f_id  \n" + " Where DOC_ID = " + int_doc_id + "  \n" + " and NVL(UDTMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9) \n";
                                 }

                                 System.out.println("query of insertion is ...  \n \n \n  \n \n  \n \n  \n \n " + str_query + " \n \n  \n \n  \n \n  \n \n");
                                 p_doc_userData.prt_vid_setQuery(str_query);
                                 if (!p_doc_userData.pbl_bln_executeQuery()) {
                                    return false;
                                 } else {
                                    pbl_cls_CMDocument doc_userData1 = new pbl_cls_CMDocument();
                                    str_query = "select UDTMRMD_id,TO_STRING(CAST(COLLECT(DTUMRE_ERR_ID_REF) AS number_7_2_ntt)) AS Errors,TO_VSTRING(CAST(COLLECT(DTUMRE_ERR_DISCRIPTION) AS varchar2_ntt)) AS ERR_DESC  from tbl_DT_mrdetail    inner join tbl_doc_index on doc_id = UDTMRD_doc_id_ref AND UDTMRD_version = doc_currentversion  inner join tbl_DT_mrmeterdetail on  UDTMRMD_UDTMRD_ID_REF =UDTMRD_id   inner join tbl_DT_mrerrors on DTUMRE_UDTMRMD_ID_REF = UDTMRMD_id where  doc_id = " + int_doc_id + " group by UDTMRMD_id ";
                                    doc_userData1.pbl_bln_addNewTable("TErrors", str_query);

                                    while(doc_userData1.pbl_bln_isNextRowAvailable("TErrors")) {
                                       str_query = "update " + p_str_tab4 + " set EXCEPTIONS = '" + doc_userData1.pbl_str_getData("TErrors", "Errors") + "'," + " ERR_DISC = '" + doc_userData1.pbl_str_getData("TErrors", "ERR_DESC") + "'" + "  where " + p_str_tab4 + "_ID =" + doc_userData1.pbl_str_getData_str("TErrors", "UDTMRMD_id") + " and " + p_str_tab1 + "_id = " + int_tab1_id;
                                       p_doc_userData.prt_vid_setQuery(str_query);
                                       if (!p_doc_userData.pbl_bln_executeQuery()) {
                                          return false;
                                       }
                                    }

                                    return true;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         } catch (Exception e) {
            System.out.println("Error in DB connection in ********** prv_bln_ViewDetail_KeyPunch()\n");
            e.printStackTrace();
            return false;
         }
      }
   }

   public String pbl_str_showWindow(String p_str_name) {
      Statement stm_st = DB.createStatement();
      int int_windowid = 0;
      String str_q = "select ad_window_id from ad_window where name='" + p_str_name + "'";

      try {
         ResultSet rst_rsFilter = stm_st.executeQuery(str_q);
         if (rst_rsFilter.next()) {
            int_windowid = rst_rsFilter.getInt("ad_window_id");
            System.out.println("window id\t=" + int_windowid);
            rst_rsFilter.close();
            stm_st.close();
            return "" + int_windowid;
         } else {
            System.out.println("Invalid Window ID (DTCMStateManager)");
            rst_rsFilter.close();
            stm_st.close();
            return "";
         }
      } catch (Exception var7) {
         System.out.println("Error in DB connection in ************ showWindow(String name)");
         return "";
      }
   }

   private boolean prv_bln_addTransaction(pbl_cls_Document bpdoc_doc, String str_query) {
      if (bpdoc_doc.pbl_bln_AddToTransaction(str_query)) {
         System.out.println("Successfull\t" + str_query);
         return true;
      } else {
         System.out.println("Unsuccessfull\t" + str_query);
         if (bpdoc_doc.pbl_bln_RollbackTransaction()) {
            System.out.println("RollbackTransaction");
            return false;
         } else {
            System.out.println("RollbackTransaction failure");
            return false;
         }
      }
   }

   public boolean pbl_bln_generateDataForMRKeypunch(pbl_cls_CMDocument p_doc_userData) {
      return this.prv_bln_ViewDetail_KeyPunch(p_doc_userData, "MR_K_TAB1", "DT_MR_MDI_K_TAB4", "DT_MR_K_TAB3");
   }

   protected void prepare() {
   }
}
