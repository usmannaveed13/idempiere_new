// Port of Compiere org.compiere.Excelfile.Pbl_cls_MR_audit_import (window 1001027 MR audit file import utility, button IMPORT_BTN,
// process 1002136), taken from the decompiled Compiere.jar (no source in E:\). Unchanged except the package and the lines marked
// "iDempiere:" (file chooser on the client PC = browser upload).
// NOTE: table TBL_AUDIT_MRINFO does not exist on LESCO (checked 14 Dec 2026), so in Compiere this import ends with an error too.
package com.lesco.process.process.cm;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import org.compiere.process.ProcessInfo;
import org.compiere.process.SvrProcess;

public class Pbl_cls_MR_audit_import extends SvrProcess {
   /** iDempiere: Compiere doIt is legacyDoIt; its result is converted by CmProcessInfo ("RtnError: x" = error), the upload by CmWebFile */
   protected String doIt() throws Exception {
      CmWebFile.begin(getProcessInfo());
      try {
         return CmProcessInfo.run(getProcessInfo(), this::legacyDoIt);
      } finally {
         CmWebFile.end();
      }
   }

   int m_int_table_id;
   int m_int_recID;
   String m_str_TableName;
   ProcessInfo m_obj_pi;
   int m_int_pid;
   private int m_User_ID = 0;
   String str_Errors = "";
   String fordoit = "";
   pbl_cls_Document obj_doc = new pbl_cls_Document();
   File file = null;
   File file1 = null;
   String path = "";
   String path_s = "";
   String str_subdiv;
   String str_batch;
   String str_path;
   String str_filename;
   boolean flag = false;

   protected void prepare() {
   }

   protected String legacyDoIt() throws Exception {
      ErrorDescription.pbl_bln_PrepareErrors();
      System.out.println("Class Pbl_cls_MR_audit_import started ........");
      // iDempiere: unused "Statement st_ST = DB.createStatement();" removed (it was never closed)
      this.m_obj_pi = this.getProcessInfo();
      this.m_int_pid = this.m_obj_pi.getAD_Process_ID();
      this.m_int_table_id = this.getTable_ID();
      this.m_int_recID = this.getRecord_ID();
      this.m_User_ID = this.getAD_User_ID(); // iDempiere: ProcessInfo.getAD_User_ID() is an Integer (may be null)
      System.out.println("The process ID for this Button Click...= " + this.m_int_pid);
      System.out.println("Table ID : " + this.m_int_table_id);
      System.out.println("**************************");
      System.out.println("Record id =" + this.m_int_recID);
      System.out.println("**************************");
      System.out.println("**************************");
      System.out.println("m_User_ID =" + this.m_User_ID);
      System.out.println("**************************");
      if (this.m_int_pid == 1002136) {
         System.out.println("MR Audit Data............. Coding  by Najib .............");
         String str_billingMont = " SELECT TO_CHAR(BILLCYC_MONTH,'Mon YY') , BILLCYC_ID  FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1";
         this.obj_doc.prt_vid_setQuery(str_billingMont);
         String billMonth3 = this.obj_doc.pbl_bln_executeQuery(1);
         int billcyc_id = Integer.parseInt(this.obj_doc.pbl_bln_executeQuery(2));
         System.out.println("YES button clicked");
         System.out.println("-------------- by Najib ............. ");
         System.out.println(" MR Audit File imprting here ............. ");
         File selectedFile = CmWebFile.upload("CIBS (Select File)"); // iDempiere: browser upload instead of JFileChooser
         // iDempiere: cancelled upload -> Compiere's own "path missing" message (Compiere failed with a NullPointerException here)
         String str_path = selectedFile == null ? "" : selectedFile.getPath();
         System.out.println("File Path = " + str_path);
         if (str_path.equals("")) {
            System.out.println("Error------> Path is missing from the selection");
            this.str_Errors = this.str_Errors + "Path is missing from the selection";
            return this.str_Errors;
         }

         BufferedReader bin = null;
         int int_counter = 0;
         int count = 0;
         int count1 = 0;
         int count2 = 0;
         int count3 = 0;

         try {
            new FileInputStream(str_path);
            FileReader freader = new FileReader(new File(str_path));
            bin = new BufferedReader(freader);
            String b = "";
            String Bill_Month = "";
            int batchNo = 0;
            int sub_batch_no = 0;
            int subdiv1 = 0;
            int Consumer_No = 0;
            String meterReading1 = "";
            String meterReading2 = "";
            String meter_status1 = "";
            String meter_status2 = "";
            String old_refNo = "";
            String reader_id = "";
            String reader_name = "";
            String snapStatus = "";
            String meterNo = "";
            int cust_id = 0;

            while((b = bin.readLine()) != null) {
               ++int_counter;
               System.out.println("length of line is **********************    " + b.length());
               System.out.println("Using spliting String  ********* ");
               Bill_Month = "";
               batchNo = 0;
               subdiv1 = 0;
               Consumer_No = 0;
               meterReading1 = "";
               meter_status1 = "";
               meterReading2 = "";
               meter_status2 = "";
               old_refNo = "";
               int total_meter = 0;
               reader_id = "";
               reader_name = "";
               sub_batch_no = 0;
               meterNo = "";
               snapStatus = "";
               String[] st = b.split(",");
               Bill_Month = st[0];
               batchNo = Integer.parseInt(st[1]);
               subdiv1 = Integer.parseInt(st[2]);
               Consumer_No = Integer.parseInt(st[3]);
               meterReading1 = st[4];
               meter_status1 = st[5];
               meterReading2 = st[6] + ' ';
               meter_status2 = st[7];
               old_refNo = st[8] + ' ';
               total_meter = Integer.parseInt(st[9]);
               reader_id = st[10] + ' ';
               reader_name = st[11];
               sub_batch_no = Integer.parseInt(st[12]);
               meterNo = st[13] + ' ';
               snapStatus = st[14] + ' ';
               System.out.println("By Najib 222***...... \n  Bill_Month " + Bill_Month + " Batch_no  " + batchNo + " Subdiv_code" + " " + subdiv1 + " Consumer_No " + Consumer_No + " Meter reading 1  " + meterReading1 + "\n Meter status 1 " + meter_status1 + " Meter Reading2  " + meterReading2 + " Meter status 2 " + meter_status2 + "  \n old RefNO " + old_refNo + " total meters " + total_meter + " Reader is " + reader_id + " \n Reader Name  " + reader_name + " Sub_batchNO " + sub_batch_no + " Meter No " + meterNo + " Snap Status is " + snapStatus);
               System.out.println("By Najib 333***...... \n  Bill_Month " + Bill_Month + " Batch_no  " + batchNo + " Subdiv_code" + " " + subdiv1 + " Consumer_No " + Consumer_No + " Meter reading 1  " + meterReading1 + "\n Meter status 1 " + meter_status1 + " Meter Reading2  " + meterReading2 + " Meter status 2 " + meter_status2 + "  \n old RefNO " + old_refNo + " total meters " + total_meter + " Reader is " + reader_id + " \n Reader Name  " + reader_name + " Sub_batchNO " + sub_batch_no + " Meter No " + meterNo + " Snap Status is " + snapStatus);
               System.out.println("Bill_Month is   " + Bill_Month + " and billMonth3 is " + billMonth3);
               if (!Bill_Month.equals(billMonth3)) {
                  return "RtnError: Month must be  .. " + billMonth3;
               }

               if (snapStatus.equals(" ") || snapStatus.equals("  ") || snapStatus.equals("") || snapStatus.equals("   ") || snapStatus.equals("    ")) {
                  System.out.println(" cust must b audit  ");
                  return "RtnError: File  must be Audited . please audit before importing .. ";
               }

               String check_count = "    select count(*) from TBL_AUDIT_MRINFO where AUDIT_B_ID_REF = " + batchNo + " AND AUDIT_SUBDIV = " + subdiv1 + " " + " AND AUDIT_CONSUMERNO = " + Consumer_No + "  and AUDIT_BILLING_MONHT  = (SELECT   TO_CHAR(BILLCYC_MONTH,'Mon YY') \n " + "  FROM TBL_MD_BILLINGCYCLES WHERE TBL_MD_BILLINGCYCLES.BILLCYC_ISCURRENT = 1 ) ";
               this.obj_doc.prt_vid_setQuery(check_count);
               int int_count = Integer.parseInt(this.obj_doc.pbl_bln_executeQuery(1));
               if (int_count >= 1) {
                  ++count1;
                  System.out.println(" count =  " + count1 + " Cust id >>>==============>  " + cust_id + " have skipted becouse this id have already imported .. checked by Najib ");
               } else {
                  String insertq = " INSERT INTO TBL_AUDIT_MRINFO ( \n   AUDIT_BILLING_MONHT,  AUDIT_B_ID_REF,  AUDIT_SUBDIV,  AUDIT_CONSUMERNO,  AUDIT_METERSTATUS1,  AUDIT_METERREADING1, \n    AUDIT_SNAPSTATUS,  AUDIT_METERNO,  AUDIT_CUST_ID_REF,  AUDIT_METERSTATUS2,  AUDIT_METERREADING2,  AUDIT_TOTAL_KWH, \n    AUDIT_READER_ID,  AUDIT_READER_NAME,  AUDIT_SUB_BATCH,  AUDIT_OLD_REFNO ) VALUES  (  \n   NVL(TRIM('" + Bill_Month + "'),' ') , " + batchNo + "," + subdiv1 + ", \n " + " " + Consumer_No + ",NVL(TRIM('" + meter_status1 + "'),' ') ,\n NVL(TRIM('" + meterReading1 + "'),' ') ," + "   NVL(TRIM('" + snapStatus + "'),' ') , NVL(TRIM('" + meterNo + "'),' ') ," + cust_id + ", " + " NVL(TRIM('" + meter_status2 + "'),' ') , \n NVL(TRIM('" + meterReading2 + "'),' ') , " + " " + total_meter + " ,NVL(TRIM('" + reader_id + "'),' ') ,\n NVL(TRIM('" + reader_name + "'),' ') , " + " " + sub_batch_no + " , NVL(TRIM('" + old_refNo + "'),' ') " + " ) \n ";
                  this.obj_doc.prt_vid_setQuery(insertq);
                  if (!this.obj_doc.pbl_bln_executeQuery()) {
                     System.out.println("Unsuccessfull\t" + insertq);
                     this.obj_doc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Audit file Import Failure.";
                  }

                  ++count;
                  System.out.println(" count is **************   " + count);
               }
            }

            bin.close();
         } catch (Exception e) {
            try {
               if (bin != null) // iDempiere: null check, so the real error is shown instead of a NullPointerException
               bin.close();
            } catch (IOException e1) {
               e1.printStackTrace();
            }

            System.out.println("Exception " + e);
            return "RtnError: " + e;
         }

         System.out.println(" Total non Audit customers " + count2);
         System.out.println(" Total non Audit customers " + count2);
         System.out.println(" Total non Audit customers " + count2);
         if (count > 0 && count1 > 0) {
            return " " + count + "   Records import Successfully \n  And \n " + count1 + "  Records have already imported of this file  ";
         }

         if (count > 0 && count1 == 0) {
            return " " + count + "   Records import Successfully ";
         }

         if (count == 0 && count1 > 0) {
            return " " + count1 + "   Records already exists  ";
         }
      }

      return this.fordoit;
   }
}
