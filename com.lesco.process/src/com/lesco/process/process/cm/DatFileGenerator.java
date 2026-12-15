// Port of Compiere org.compiere.rep.DatFileGenerator (window 1000898 MR Pre-enter Generator (Dat File), button GENERATE, process 1001843),
// taken from the decompiled Compiere.jar (no source in E:\). Unchanged except the package and the lines marked "iDempiere:"
// (folder chooser + FileWriter on the client PC = file written on the server and offered as a browser download).
package com.lesco.process.process.cm;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import org.compiere.process.ProcessInfo;
import org.compiere.process.SvrProcess;

public class DatFileGenerator extends SvrProcess {
   /** iDempiere: Compiere doIt is legacyDoIt; its result is converted by CmProcessInfo ("RtnError: x" = error), the download by CmWebFile */
   protected String doIt() throws Exception {
      CmWebFile.begin(getProcessInfo());
      try {
         return CmProcessInfo.run(getProcessInfo(), this::legacyDoIt);
      } finally {
         CmWebFile.end();
      }
   }

   private String m_pvt_str_Errors = "";
   private ArrayList m_al_ErrorCodes = new ArrayList();
   int m_int_table_id;
   int m_int_recID;
   String m_str_TableName;
   ProcessInfo m_obj_pi;
   int m_int_pid;
   private int m_User_ID = 0;
   String str_Errors = "";
   pbl_cls_Document obj_doc = new pbl_cls_Document();
   File file = null;
   String path = "";
   String str_subdiv;
   String str_batch;
   String str_path;
   String str_filename;
   boolean flag = false;

   protected void prepare() {
   }

   protected String legacyDoIt() throws Exception {
      ErrorDescription.pbl_bln_PrepareErrors();
      System.out.println("Class DatFileGenerator started ........");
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
      if (1001839 == this.m_int_pid || 1001843 == this.m_int_pid) {
         System.out.println("*************************************************");
         System.out.println("*     \tGenerating DAT File\t\t\t        \t*");
         System.out.println("*************************************************");
         String str = "select BATCHNO , SUBDIV from  DAT_FILETB1 where DAT_FILETB1_ID = " + this.m_int_recID;
         int batch = 0;
         int subdiv = 0;
         this.obj_doc.prt_vid_setQuery(str);

         try {
            batch = Integer.parseInt(this.obj_doc.pbl_bln_executeQuery(1));
            subdiv = Integer.parseInt(this.obj_doc.pbl_bln_executeQuery(2));
         } catch (Exception e) {
            e.printStackTrace();
         }

         String query = "Select subdiv_code from vu_subdiv_hierarchy where subdiv_id =" + subdiv;

         try {
            this.obj_doc.prt_vid_setQuery(query);
            subdiv = Integer.parseInt(this.obj_doc.pbl_bln_executeQuery(1));
         } catch (Exception e) {
            e.printStackTrace();
         }

         System.out.println("Batch no = " + batch);
         System.out.println("Subdivision  = " + subdiv);
         // iDempiere: JFileChooser ("Browse the folder to process", folders only) removed - the file is offered as a browser download
         if (batch == 0 || subdiv == 0) {
            return "RtnError: Give  Batch and Subdivision.";
         }

         String str_batch = Integer.toString(batch);
         int div = subdiv / 10;
         System.out.println("str_div:" + div);
         System.out.println("str_batch:" + str_batch);
         if (str_batch.length() == 1) {
            str_batch = '0' + str_batch;
         }

         Date d = new Date();
         SimpleDateFormat ft = new SimpleDateFormat("yyyyMM");
         String date = ft.format(d);
         this.file = CmWebFile.newFile("HHUMF-" + subdiv + "-B" + str_batch + "-M" + date + ".dat"); // iDempiere: server temp file, downloaded below
         this.path = this.file.getPath();
         System.out.println("path is " + this.path);

         if (this.path.equals("")) {
            System.out.println("Error------> Path is missing from the selection");
            this.str_Errors = this.str_Errors + "Path is missing from the selection";
            return this.str_Errors;
         }

         String str_data_qry = "SELECT ' '|| TO_CHAR(SYSDATE,'YYYYMM')||LPAD(CUST_B_ID_REF,2,0)||OU_CODE||'00'||LPAD(CUST_CONSUMERNO,7,0)||RPAD(SUBSTR(CUST_NAME,1,30),30,' ')|| RPAD(SUBSTR(NVL(CUST_RELATIONNAME,' '),1,30),30,' ')||RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' ')||RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' ')|| LPAD(nvl(CUST_CELL,000000000000),12,0)||LPAD(TRF_CODE,2,0)||LPAD(NVL(TRIM(TO_CHAR(CUST_CNG_REF_MONTH,'YYYYMM')),'000000'),6,0)|| LPAD(NVL(TRIM(REPLACE(CUST_OLD_REFNO,'-','')),'00000000000000'),14,0)||LPAD(NVL(TRIM(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD')),'00000000'),8,0)||0|| TRIM(TO_CHAR(CUST_LOAD,'00000.00'))||LPAD(NVL(CUST_NOOFACS,0),2,0)||NVL(CUST_SEASONALCODE,0)||LPAD(NVL(CUST_SEASONANAGE,0),2,0)||LPAD(NVL(GDC_CODE,0),5,0)|| LPAD(NVL(SCC_CODE,0),4,0)||LPAD(NVL(CUST_NOOFTVSETS,0),3,0)||NVL(to_char(CUST_RURALURBAN),' ')||NVL(CUST_ELECTRICITYDUTY,0)||NVL(CUST_INCOMETAXCODE,0)|| MAX(NVL(CASE WHEN CMD_SETNO = 1 THEN ML_CODE END,' '))||MAX(TBL_MD_CUSTOMERS.TOTAL_KWH_METER)||SUM(CASE WHEN CMD_METERCATEGORY = 1 THEN 1 END )||'0'|| MAX(CUST_SUPPLYPOINTS)||LPAD(NVL(CDI_DEFAULTISSUENO,0),14,0)||LPAD(NVL(TO_CHAR(CDI_DEFAULTISSUEDATE,'YYYYMMDD'),'00000000'),8,0)||  LPAD(NVL(TO_CHAR(CDI_DEFAULTEXECUTIONDATE ,'YYYYMMDD'),'00000000'),8,0)|| CASE WHEN CUST_STATUS IN (0,1) THEN ' ' WHEN CUST_STATUS = 3 THEN 'R' ELSE 'M' END||NVL(CDI_DEFAULTLEVEL,0)||LPAD(NVL(TO_CHAR(CDI_RECONNECTIONDATE ,'YYYYMMDD'),'99999999'),8,0)||MAX(LPAD(CASE           WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN F_CODE ELSE 0 END,6,0))|| MAX(CASE                WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)||  MAX(NVL(LPAD(CASE       WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE           WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'00000.000')))|| MAX(LPAD(CASE           WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(LPAD(CASE           WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_RESETNO,0) ELSE 0 END,3,0))|| MAX(LPAD(CASE           WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))||'000000000'||' '||'000000000'|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t    WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))||MAX(CASE      \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| ' '||'000000000'||'000000000'|| MAX(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t    WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_KVARHCODE,0) ELSE 0 END,1,0))||MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||' '|| '000000000'|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN F_CODE ELSE 0 END,6,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'00000.000')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_RESETNO,0) ELSE 0 END,3,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||' '||'000000000'|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))||' '||'000000000'||'000000000'|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_KVARHCODE,0) ELSE 0 END,1,0))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 2 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||' '||'000000000'||MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN F_CODE ELSE 0 END,6,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'00000.000')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_RESETNO,0) ELSE 0 END,3,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||' '||'000000000'||MAX(CASE      \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)||MAX(NVL(LPAD(CASE \t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)||MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| ' '||'000000000'||'000000000'||MAX(CASE      \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_KVARHCODE,0) ELSE 0 END,1,0))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 3 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||' '||'000000000'||MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN F_CODE ELSE 0 END,6,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'00000.000')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'00000.000')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_RESETNO,0) ELSE 0 END,3,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 3 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||' '||'000000000'||MAX(CASE      \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 1 THEN NVL(CMD_LOCKTIMEREAD,0) ELSE 0 END,'000000000.00')))|| ' '||'000000000000000000'||MAX(CASE      \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN CASE WHEN CMD_METERSTATUS<0 THEN to_char(9) ELSE to_char(CMD_METERSTATUS) END ELSE ' ' END)|| MAX(NVL(LPAD(CASE \t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN to_char(CMD_METERNUMBER) ELSE '' END,10,' '),'          '))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN MANUF_CODE ELSE 0 END,2,0))|| MAX(CASE      \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN LPAD(NVL(MT_FUNCTION,0),2,0)||NVL(MT_BASE,0)||NVL(MT_VOLTSPHASEWIRES,0)||LPAD(NVL(MT_AMPERES,0),2,0) ELSE '000000' END)|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_KVARHCODE,0) ELSE 0 END,1,0))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_MULTIPLYINGFACTOR,0) ELSE 0 END,'0000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PRESENTREADING,0) ELSE 0 END,'000000000.00')))|| MAX(TRIM(TO_CHAR(CASE \tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_PREVIOUSREADING,0) ELSE 0 END,'000000000.00')))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN CMD_METERRANGE ELSE 0 END,2,0))|| MAX(LPAD(CASE \t\t\tWHEN CMD_SETNO = 4 AND CMD_METERCATEGORY = 2 THEN NVL(CMD_DEFECTIVEAGE,0) ELSE 0 END,3,0))|| '000000000'||' '|| '000000000'||'                                                                                         'FROM TBL_MD_CUSTOMERS INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF INNER JOIN TBL_MD_CUSTOMERACCOUNT ON CA_CUST_ID_REF = CUST_ID INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CMD_CUST_ID_REF = CUST_ID AND CMD_METERSTATUS >= CASE WHEN CUST_STATUS IN (-3,-2,2) THEN -2 ELSE 0 END AND CMD_METER_ID = CASE WHEN CUST_STATUS <> 2 THEN CMD_METER_ID ELSE  (SELECT MAX(I.CMD_METER_ID) FROM TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 AND I.CMD_METERCATEGORY = 1 AND I.CMD_CUST_ID_REF = CUST_ID ) END INNER JOIN TBL_MD_FEEDERS ON F_ID = CMD_F_ID_REF INNER JOIN TBL_MD_METERTYPES ON MT_ID = CMD_MT_ID_REF INNER JOIN TBL_MD_MANUFACTURERS ON MANUF_ID = MT_MANUF_ID_REF INNER JOIN TBL_MD_METERLOCATIONS ON ML_ID = CMD_ML_ID_REF INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = CA_BILLCYC_ID_REF INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF LEFT OUTER JOIN TBL_MD_GOVTDEPTCODES ON GDC_ID = CUST_GDC_ID_REF LEFT OUTER JOIN TBL_MD_STANDARDCLASSCODES ON SCC_ID = CUST_SCC_ID_REF LEFT OUTER JOIN TBL_MD_CUSTOMERDEFAULTINFO ON CDI_CUST_ID_REF = CUST_ID WHERE CUST_B_ID_REF = " + batch + " AND OU_CODE = " + subdiv + " GROUP BY TRIM(TO_CHAR(BILLCYC_MONTH,'YYYYMM')),LPAD(CUST_B_ID_REF,2,0),LPAD(nvl(CUST_CELL,000000000000),12,0),OU_CODE,LPAD(CUST_B_ID_REF,2,0),LPAD(CUST_CONSUMERNO,7,0), " + "RPAD(SUBSTR(CUST_NAME,1,30),30,' '),RPAD(SUBSTR(NVL(CUST_RELATIONNAME,' '),1,30),30,' '),RPAD(SUBSTR(NVL(CUST_ADDRESS1,' '),1,30),30,' '),RPAD(SUBSTR(NVL(CUST_ADDRESS2,' '),1,30),30,' '), " + "LPAD(TRF_CODE,2,0),LPAD(NVL(TRIM(TO_CHAR(CUST_CNG_REF_MONTH,'YYYYMM')),'000000'),6,0),NVL(TRIM(REPLACE(CUST_OLD_REFNO,'-','')),'00000000000000'),LPAD(NVL(TRIM(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD')),'00000000'),8,0), " + "TRIM(TO_CHAR(CUST_LOAD,'00000.00')),LPAD(NVL(CUST_NOOFACS,0),2,0),NVL(CUST_SEASONALCODE,0),LPAD(NVL(CUST_SEASONANAGE,0),2,0),LPAD(NVL(GDC_CODE,0),5,0), " + "LPAD(NVL(SCC_CODE,0),4,0),LPAD(NVL(CUST_NOOFTVSETS,0),3,0),NVL(to_char(CUST_RURALURBAN),' '),NVL(CUST_ELECTRICITYDUTY,0),NVL(CUST_INCOMETAXCODE,0),LPAD(NVL(CDI_DEFAULTISSUENO,0),14,0), " + "LPAD(NVL(TO_CHAR(CDI_DEFAULTISSUEDATE,'YYYYMMDD'),'00000000'),8,0),LPAD(NVL(TO_CHAR(CDI_DEFAULTEXECUTIONDATE ,'YYYYMMDD'),'00000000'),8,0),CASE WHEN CUST_STATUS IN (0,1) THEN ' ' WHEN CUST_STATUS = 3 THEN 'R' ELSE 'M' END, " + "NVL(CDI_DEFAULTLEVEL,0),LPAD(NVL(TO_CHAR(CDI_RECONNECTIONDATE ,'YYYYMMDD'),'99999999'),8,0) " + "ORDER BY LPAD(CUST_B_ID_REF,2,0),OU_CODE,LPAD(CUST_CONSUMERNO,7,0) ";
         String str_header = "";
         String str_count_qry = "SELECT COUNT(*) FROM (" + str_data_qry + ") ";
         String str_total_rec = "";
         int totalrec = 0;

         try {
            totalrec = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(str_count_qry);
            str_total_rec = Integer.toString(totalrec);
            System.out.println("total rec: " + totalrec);
            if (totalrec > 0) {
               int len = str_total_rec.length();
               if (len < 7 && totalrec >= 0) {
                  String tempforzero = "";

                  for(int i = 0; i < 7 - len; ++i) {
                     tempforzero = tempforzero + '0';
                  }

                  str_total_rec = tempforzero + str_total_rec;
                  System.out.println("total rec str: " + str_total_rec);
               }
            }
         } catch (Exception e) {
            System.out.print("Error while getting total records count.....");
            e.printStackTrace();
            this.str_Errors = this.str_Errors + "Unable to get total records from database. please try again";
            return this.str_Errors;
         }

         if (totalrec == 0) {
            this.str_Errors = this.str_Errors + "No Records found.";
         }

         if (totalrec <= 0) {
            System.out.println("No Data found.");
            this.str_Errors = this.str_Errors + "No Data found.";
            return this.str_Errors;
         }

         str_header = "H" + div + str_batch + date + str_total_rec;
         String spaces1392 = "";

         for(int i = 0; i < 1392; ++i) {
            spaces1392 = spaces1392 + ' ';
         }

         str_header = str_header + spaces1392;
         System.out.println("Length of header is :" + str_header.length());
         FileWriter fw = new FileWriter(this.path);
         PrintWriter pw = new PrintWriter(fw);
         pw.print(str_header + CmWebFile.EOL); // iDempiere: println on the Windows client wrote CRLF; the server may be Linux
         System.out.println("header: " + str_header);
         if (this.obj_doc.pbl_bln_addNewTable("ReportData", str_data_qry)) {
            System.out.println("in addNewTable");
            if (!this.obj_doc.pbl_bln_isNextRowAvailable("ReportData")) {
               System.out.println("No Rows Available in the table");
               this.str_Errors = this.str_Errors + "No Rows Available in the table";
            } else {
               System.out.println("in if(nextrowavailable)");

               for(int counter = 0; this.obj_doc.pbl_bln_isNextRowAvailable("ReportData"); pw.print(this.obj_doc.pbl_str_getData("ReportData", 1).toString() + CmWebFile.EOL)) { // iDempiere: CRLF as above
                  if (counter++ == 0) {
                     System.out.println("in while(nextrowavailable)");
                  }
               }

               System.out.println("File writed completely");
            }
         }

         fw.close();
         pw.close();
         CmWebFile.download(this.file); // iDempiere: the written file goes to the user's browser (Compiere wrote it into the chosen folder)
         // iDempiere: PATH = the file name only (Compiere stored the folder on the user's PC; the server temp folder means nothing to the user)
         spaces1392 = " INSERT INTO DAT_FILETB1(DAT_FILETB1_ID , BATCHNO , SUBDIV , PATH , AD_ORG_ID , AD_CLIENT_ID , UPDATEDBY , CREATEDBY , CREATED, UPDATED ,ISACTIVE) VALUES ( " + this.m_int_recID + " , " + batch + " , " + subdiv + " , '" + this.file.getName() + "' , 0,0,0,0,sysdate,sysdate,'Y')";
         this.obj_doc.pbl_bln_StartTransaction();
         if (!this.obj_doc.pbl_bln_AddToTransaction(spaces1392)) {
            this.obj_doc.pbl_bln_RollbackTransaction();
            return "RtnError: Browsing Failier";
         }

         this.obj_doc.pbl_bln_CommitTransaction();
      }

      this.str_Errors = this.str_Errors + "File Generated Successfully";
      return this.str_Errors;
   }
}
