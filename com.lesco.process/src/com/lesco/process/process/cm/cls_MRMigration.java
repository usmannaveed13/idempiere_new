// Port of Compiere org.compiere.apps.cm.cls_MRMigration, taken from the decompiled Compiere.jar (03 Aug 2026; the team lead source is older). Unchanged except
// the package and the lines marked "iDempiere:" (file / folder chooser = browser upload / download, question boxes, window calls).
package com.lesco.process.process.cm;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.StringTokenizer;

class cls_MRMigration {
   public String str_BatchNo = "";
   public String str_currentBillMonth = "";
   public String str_nextBillMonth = "";
   public String str_Subdiv_code = "";
   public Hashtable<String, CustomerMRData> div_importData = new Hashtable();

   public String copyData(String Source) {
      int int_counter = 0;

      try {
         new FileInputStream(Source);
         FileReader freader = new FileReader(new File(Source));
         BufferedReader bin = new BufferedReader(freader);
         pbl_cls_Document userDoc = new pbl_cls_Document();
         String str_query = "DELETE FROM TBL_MASTER_DATA_MR WHERE MR_BATCHNO = " + this.str_BatchNo + " AND MR_SUBDIVCODE = " + this.str_Subdiv_code;
         userDoc.prt_vid_setQuery(str_query);
         userDoc.pbl_bln_executeQuery();

         String b;
         while((b = bin.readLine()) != null) {
            ++int_counter;
            System.out.println(b);
            System.out.println(b.length());
            if (b.length() != 73) {
               b = "" + 1 / 0;
            }

            str_query = "INSERT INTO TBL_MASTER_DATA_MR ( \n  REC_NO           , \n  MR_BATCHNO       , \n  CONS_CLASS_CD    , \n  MR_SUBDIVCODE    , \n  MR_CONSNO        , \n  MR_ADVANCEUNITS   , \n  MR_PRESENTREADING ,\n  LOCK_READING      ,\n  PREV_READING      , \n  KWH_METER_RANGE   , \n  MD_DP_CODE        , \n  MR_SETNO          , \n  TOTAL_KWH_METER   ,\n  MR_METERSTATUS     , \n  AVG_EST_CD         , \n  M_FACTOR           , \n  LOCK_PERIOD        , \n  OK_CODE            , \n  E_CODE             , \n  A_CODE            \n) \n VALUES( \n '" + b.substring(0, 5) + "', \n" + " '" + b.substring(5, 7) + "', \n" + " '" + b.substring(7, 8) + "', \n" + " '" + b.substring(8, 13) + "', \n" + " '" + b.substring(13, 20) + "', \n" + " '" + b.substring(20, 29) + "', \n" + " '" + b.substring(29, 38) + "', \n" + " '" + b.substring(38, 47) + "', \n" + " '" + b.substring(47, 56) + "', \n" + " '" + b.substring(56, 57) + "', \n" + " '" + b.substring(57, 58) + "', \n" + " '" + b.substring(58, 59) + "', \n" + " '" + b.substring(59, 60) + "', \n" + " '" + b.substring(60, 61) + "', \n" + " '" + b.substring(61, 62) + "', \n" + " '" + b.substring(62, 67) + "', \n" + " '" + b.substring(67, 70) + "', \n" + " '" + b.substring(70, 71) + "', \n" + " '" + b.substring(71, 72) + "', \n" + " '" + b.substring(72, 73) + "' \n" + " )";
            userDoc.prt_vid_setQuery(str_query);
            userDoc.pbl_bln_executeQuery();
         }

         bin.close();
         str_query = "SELECT COUNT(*) FROM TBL_MASTER_DATA_MR WHERE MR_BATCHNO = " + this.str_BatchNo + " AND MR_SUBDIVCODE = " + this.str_Subdiv_code;
         userDoc.prt_vid_setQuery(str_query);
         int inserted_records = 0;

         try {
            inserted_records = Integer.parseInt(userDoc.pbl_bln_executeQuery(1));
         } catch (Exception ex) {
            ex.printStackTrace();
         }

         if (inserted_records == int_counter) {
            return String.valueOf(int_counter);
         } else {
            return String.valueOf(-int_counter);
         }
      } catch (Exception e) {
         System.out.println("Exception " + e);
         return String.valueOf(-int_counter);
      }
   }

   public String copyData_ofAMR(int m_bill_month, int document_id, int rec_id, pbl_cls_Document m_userDoc, int batch, int subd, int m_int_UserID, int m_int_OU_ID, int int_doct_id, int Current_Version, int status) {
      System.out.println(" copyData_ofAMR Function stated here ..................    ");
      String Select = "BILLING_BATCH_DATA ";
      String prod_table = "BILLING_BATCH_DATA";
      String where = " where NVL(IMPORT_STATUS,0) <> 1 AND SUB_DIV_CODE = " + subd + "  AND  BATCH_NO =  " + batch + " AND   TO_CHAR(TO_DATE(BILLING_MONTH , 'YYYY-MM'),'YYYYMM') IN ( " + m_bill_month + ") ";
      if (true)
         return "RtnError: AMR import is not available in iDempiere."; // iDempiere: was DCH (external AMR database)
      int records = 0;
      if (int_doct_id == 4) {
         System.out.println("importing for general batches started here TYPE 4 ............    ");
         String update_query = "";
         int int_counter = 0;
         BufferedReader bin = null;

         try {
            String query_ = " SELECT  \n    count(*)  \n   FROM TBL_MRDETAIL  \n   INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF  \n    INNER JOIN BILLING_BATCH_DATA ON CUSTOMER_ID = CUST_ID   AND TO_CHAR(TO_DATE(BILLING_MONTH , 'YYYY-MM'),'YYYYMM') = " + m_bill_month + "  \n" + "   INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF  \n" + "   WHERE UMRD_DOC_ID_REF = " + document_id + " AND UMRD_VERSION = " + Current_Version + "   AND ABS(CUST_STATUS) <> 2" + " AND  NVL(CUST_ISAMR,0) =  1   " + " AND CUST_B_ID_REF =" + batch + "  and  OU_CODE = " + subd;
            m_userDoc.prt_vid_setQuery_withnoquery(query_);
            int count_ = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
            if (count_ == 0) {
               return "RtnError: AMR is not Available for Batch = " + batch + " and Sub Division = " + subd;
            }

            int count = 0;
            String str_query = "  SELECT  \n     CUST_B_ID_REF, \n    CUST_ID,\n   OU_CODE, \n    LPAD(CUST_CONSUMERNO,7,0) CUST_CONSUMERNO, \n   UMRMD_ID, \n   UMRD_ID, \n    UMRMD_SETNO , UMRMD_metercategory , \n   CASE WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =1 THEN KWH_ADV_UNITS_SET1\n        WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =1 THEN NVL(KWH_ADV_UNITS_SET2,0)\n        WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =1 THEN NVL(KWH_ADV_UNITS_SET3,0) \n        WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =1 THEN NVL(KWH_ADV_UNITS_SET4,0) END KWH_ADV_UNITS_SET, \n    CASE WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =1 THEN NVL(KWH_PRS_READING_SET1,0)  \n        WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =1 THEN NVL(KWH_PRS_READING_SET2,0)  \n       WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =1 THEN NVL(KWH_PRS_READING_SET3,0) \n        WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =1 THEN NVL(KWH_PRS_READING_SET4,0) END KWH_PRS_READING_SET,     \n    CASE WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =1 THEN NVL(METER_STATUS_KWH_SET1,0) \n     WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =1 THEN NVL(METER_STATUS_KWH_SET2,0) \n     WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =1 THEN NVL( METER_STATUS_KWH_SET3,0) \n    WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =1 THEN NVL(METER_STATUS_KWH_SET4,0) END METER_STATUS_KWH_SET,  \n    UMRMD_PRESENTREADING , UMRMD_MULTIPLYINGFACTOR , UMRMD_PREVIOUSREADING , UMRMD_METERRANGE  \n   FROM TBL_MRDETAIL   \n  INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF  \n  INNER JOIN BILLING_BATCH_DATA ON CUSTOMER_ID = CUST_ID AND TO_CHAR(TO_date(BILLING_MONTH , 'YYYY-MM'),'YYYYMM') = " + m_bill_month + " \n" + "  INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF  \n" + "  INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID  \n" + "   WHERE UMRD_DOC_ID_REF = " + document_id + " AND UMRD_VERSION = " + Current_Version + " and ABS(CUST_STATUS) <> 2" + "   AND  NVL(CUST_ISAMR,0) =  1   " + "  AND CUST_B_ID_REF =" + batch + "  and  OU_CODE = " + subd;
            if (!m_userDoc.pbl_bln_addNewTable("MR_TABLE", str_query)) {
               System.out.println("**** Error in adding new table AMR Import Utility");
               m_userDoc.pbl_vid_removeTable("MR_TABLE");
               return "RtnError: AMR Import Failure.";
            }

            int iterate = 0;
            if (!m_userDoc.pbl_bln_StartTransaction()) {
               return "RtnError: AMR Import Failure.";
            }

            while(m_userDoc.pbl_bln_isNextRowAvailable("MR_TABLE")) {
               int cust_id_ref = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE", "CUST_ID"));
               System.out.println("Customer id  is ==== " + cust_id_ref);
               int record2 = 0;
               double kwh1 = (double)0.0F;
               double presentreading1 = (double)0.0F;
               int cust_id_ref2 = 0;
               int kwh_meterstatusSet1 = 0;
               int umrmd_id = 1;

               try {
                  cust_id_ref2 = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE", "CUSTOMER_ID"));
               } catch (Exception var49) {
                  cust_id_ref2 = 0;
               }

               try {
                  kwh1 = Double.parseDouble(m_userDoc.pbl_str_getData("MR_TABLE", "KWH_ADV_UNITS_SET"));
               } catch (Exception var48) {
                  cust_id_ref2 = 0;
               }

               try {
                  presentreading1 = Double.parseDouble(m_userDoc.pbl_str_getData("MR_TABLE", "KWH_PRS_READING_SET"));
               } catch (Exception var47) {
                  presentreading1 = (double)0.0F;
               }

               try {
                  kwh_meterstatusSet1 = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE", "METER_STATUS_KWH_SET"));
               } catch (Exception var46) {
                  kwh_meterstatusSet1 = 0;
               }

               try {
                  umrmd_id = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_ID"));
               } catch (Exception var45) {
                  umrmd_id = 1;
               }

               System.out.println("kwh1 is ***********   " + kwh1);
               System.out.println("presentreading1 is ***********   " + presentreading1);
               System.out.println("kwh_meterstatusSet1 is ***********   " + kwh_meterstatusSet1);
               update_query = "UPDATE TBL_MRMETERDETAIL \n  set   UMRMD_METERSTATUS = " + kwh_meterstatusSet1 + ", \n " + "    UMRMD_UNITSADVANCED =  " + kwh1 + ", \n " + "    UMRMD_PRESENTREADING = round(" + presentreading1 + ") \n " + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
               if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                  System.out.println("Unsuccessfull\t" + update_query);
                  m_userDoc.pbl_bln_RollbackTransaction();
                  return "RtnError: AMR Import Failure.";
               }

               ++records;
               System.out.println(" total records ..............  " + records);
            }

            System.out.println(" total records ..............  " + records);
            m_userDoc.pbl_vid_removeTable("MR_TABLE");
            int Prev_version = Current_Version;
            Current_Version = Current_Version;
            update_query = " update tbl_doc_index set DOC_ISPOSTED = 9  where DOC_ID = " + document_id;
            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: AMR Import Failure.";
            }

            if (status != 17) {
               update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
               update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + "," + -Current_Version + ",'MR Under Process (AMR IMPORT) RE IMPORT ',2,2)";
            } else {
               update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
               update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + ",0,'MR Under Process (AMR IMPORT)',2,2)";
            }

            try {
               if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                  System.out.println("Unsuccessfull\t" + update_query);
                  m_userDoc.pbl_bln_RollbackTransaction();
                  return "RtnError: AMR Import Failure.";
               }
            } catch (Exception var44) {
               System.out.println("***** Error in getting document type from prv_int_reconcile()");
            }

            System.out.println(" Total Record  = " + int_counter + "  Iteration value is " + iterate);
            update_query = "DELETE FROM MR_K_TAB2 WHERE MR_K_TAB1_ID = " + rec_id;
            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: AMR Import Failure.";
            }

            update_query = "INSERT INTO MR_K_TAB2 ( \n MR_K_TAB1_ID, \n ISOVERLOOKED, \n FEDER, \n TARIF, \n SANC_LOAD, \n CUSTOMER_ID, \n REF_NO, \n MF, \n METER_SEQ, \n METER_RANGE, \n PRE_METER_STATUS, \n PRE_METER_READING, \n CORRES_MONTH_UNITS, \n ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID, \n METER_STATUS, \n PRES_MR, \n UNITS_ADVANCED, \n UNITS_TOBE_BILLED, \n MR_K_TAB2_ID, \n CUST_STATUS, \n REC_ID, \n CUST_ISWAPDAEMPLOYEE, \n PRV_MONTH_UNITS, \n LOCKTIMEREAD)  \n SELECT  " + rec_id + ", \n" + " 'N' , \n" + "  LPAD(F_CODE,6,0), \n" + "  LPAD(TRF_CODE,2,0), \n" + "  CUST_LOAD, \n" + "  CUST_ID, \n" + "  (LPAD(B_NO,2,0)  ||'-'|| OU_CODE ||'-'||LPAD(CUST_CONSUMERNO,7,0)), \n" + "  UMRMD_MULTIPLYINGFACTOR, \n" + "  UMRMD_SETNO, \n" + "  UMRMD_METERRANGE AS METERRANGE, \n" + "  UMRMD_PREVOUSMETERSTATUS AS PREV_METER_STATUS, \n" + "  UMRMD_PREVIOUSREADING,  \n" + "  UMRMD_CORRESPONDINGMONTHUNITS, \n" + "  CASE WHEN UMRD_CUSTOMERSTATUS IN(-3,-2,2)  THEN 'N' ELSE 'Y' END,SYSDATE,0,SYSDATE,0,0,0, \n" + "  CASE WHEN UMRMD_METERSTATUS = 0 THEN '' ELSE TO_CHAR(UMRMD_METERSTATUS) END, \n" + "  UMRMD_PRESENTREADING, \n" + "  UMRMD_UNITSADVANCED, \n" + "  UMRMD_UNITSTOBEBILLED, \n" + "  UMRMD_ID, \n" + "  UMRD_CUSTOMERSTATUS, \n" + "  MR_K_TAB2_ID.NEXTVAL, \n" + "  CUST_ISWAPDAEMPLOYEE, \n" + "  UMRMD_PREVIOUSMONTHUNITS, \n" + "  UMRMD_LOCKTIMEREAD \n" + " FROM  TBL_MRDETAIL  \n" + " INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n" + " INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF  \n" + " INNER JOIN TBL_MD_BATCHES ON  B_ID = CUST_B_ID_REF  \n" + " INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + " INNER JOIN TBL_MRMETERDETAIL ON UMRD_ID=UMRMD_UMRD_ID_REF   \n" + " INNER JOIN TBL_MD_FEEDERS  ON  UMRMD_F_ID_REF = F_ID \n" + " WHERE UMRD_DOC_ID_REF = " + document_id + "    \n" + " \tAND UMRD_VERSION = " + Prev_version + " \n" + " \tAND NVL(UMRMD_METERSTATUS,0) IN (0,1,2,3,4,5,6,7,8,9) ";
            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: AMR Import Failure.";
            }
         } catch (Exception e) {
            try {
               bin.close();
            } catch (IOException e1) {
               e1.printStackTrace();
            }

            System.out.println("Exception " + e);
            return "RtnError: " + e;
         }

         if (!m_userDoc.pbl_bln_CommitTransaction()) {
            System.out.println("******** Error in commiting oracle connection ");
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: AMR Import Failure.";
         }
      }

      if (int_doct_id == 5 || int_doct_id == 6) {
         System.out.println("importing for general batches started here TYPE 4 ............    ");
         String update_query = "";
         int int_counter = 0;
         BufferedReader bin = null;

         try {
            String query_ = " SELECT  \n    count(*)  \n   FROM TBL_MRDETAIL  \n   INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF  \n    INNER JOIN BILLING_BATCH_DATA ON CUSTOMER_ID = CUST_ID AND TO_CHAR(TO_date(BILLING_MONTH , 'YYYY-MM'),'YYYYMM') = " + m_bill_month + "  \n" + "   INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF  \n" + "   WHERE UMRD_DOC_ID_REF = " + document_id + " AND UMRD_VERSION = " + Current_Version + " and ABS(CUST_STATUS) <> 2" + "   AND  NVL(CUST_ISAMR,0) =  1   " + "  AND CUST_B_ID_REF =" + batch + "  and  OU_CODE = " + subd;
            m_userDoc.prt_vid_setQuery(query_);
            int count_ = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
            if (count_ == 0) {
               return "RtnError: AMR is not Available for Batch = " + batch + " and Sub Division = " + subd;
            }

            int count = 0;
            String str_query_MDI = " SELECT   \n    CUST_B_ID_REF,  \n     CUST_ID, \n      OU_CODE,  \n     LPAD(CUST_CONSUMERNO,7,0) CUST_CONSUMERNO,  \n     UMRMD_ID,  \n      UMRD_ID,  \n      UMRMD_SETNO , UMRMD_metercategory ,  \n     CASE WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =1 THEN  NVL(KWH_ADV_UNITS_SET1,0) \n     WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =1 THEN NVL(KWH_ADV_UNITS_SET2,0) \n     WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =1 THEN NVL(KWH_ADV_UNITS_SET3,0)  \n     WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =1 THEN NVL(KWH_ADV_UNITS_SET4,0) \n     WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =2 THEN NVL(KVARH_ADV_UNITS_SET1,0) \n     WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =2 THEN NVL(KVARH_ADV_UNITS_SET2,0) \n     WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =2 THEN NVL(KVARH_ADV_UNITS_SET3,0)  \n     WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =2 THEN NVL(KVARH_ADV_UNITS_SET4,0)  \n      WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory = 3 THEN NVL(MDI_PRS_ADV_READING_SET1,0) \n     WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory  = 3 THEN NVL(MDI_PRS_ADV_READING_SET2,0) \n     WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory  = 3 THEN NVL(MDI_PRS_ADV_READING_SET3,0)  \n     WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory  = 3 THEN NVL(MDI_PRS_ADV_READING_SET4,0)  \n     END ADV_UNITS_SET_WISE,      \n   CASE WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =1 THEN NVL(KWH_PRS_READING_SET1,0)   \n       WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =1 THEN NVL(KWH_PRS_READING_SET2,0)  \n        WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =1 THEN NVL(KWH_PRS_READING_SET3,0)  \n       WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =1 THEN NVL(KWH_PRS_READING_SET4,0)  \n       WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =2 THEN NVL(KVARH_PRS_READING_SET1,0)   \n       WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =2 THEN NVL(KVARH_PRS_READING_SET2,0)   \n       WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =2 THEN NVL(KVARH_PRS_READING_SET3,0)  \n       WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =2 THEN NVL(KVARH_PRS_READING_SET4,0) \n       WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =3 THEN NVL(MDI_PRS_CUM_READING_SET1,0)   \n       WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =3 THEN NVL(MDI_PRS_CUM_READING_SET2,0)   \n       WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =3 THEN NVL(MDI_PRS_CUM_READING_SET3,0)  \n      WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =3 THEN NVL(MDI_PRS_CUM_READING_SET4,0) \n      END PRS_READING_SET_WISE,           \n    CASE WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =1 THEN NVL(METER_STATUS_KWH_SET1,0)  \n     WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =1 THEN NVL(METER_STATUS_KWH_SET2,0)  \n     WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =1 THEN NVL( METER_STATUS_KWH_SET3,0)  \n      WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =1 THEN NVL(METER_STATUS_KWH_SET4,0)   \n      WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =2 THEN NVL(METER_STATUS_KVARH_SET1,0)  \n      WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =2 THEN NVL(METER_STATUS_KVARH_SET2,0)  \n     WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =2 THEN NVL( METER_STATUS_KVARH_SET3,0)  \n     WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =2 THEN NVL(METER_STATUS_KVARH_SET4,0)   \n     WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =3 THEN NVL(METER_STATUS_MDI_SET1,0)  \n     WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =3 THEN NVL(METER_STATUS_MDI_SET2,0)  \n     WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =3 THEN NVL( METER_STATUS_MDI_SET3,0)  \n      WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =4 THEN NVL(METER_STATUS_MDI_SET4,0)   \n       END METER_STATUS_SET_WISE,   \n     CASE WHEN UMRMD_SETNO = 1 AND UMRMD_metercategory =3 THEN NVL(MDI_RESET_NO_SET1,0)    \n     WHEN UMRMD_SETNO = 2 AND UMRMD_metercategory =3 THEN NVL(MDI_RESET_NO_SET2,0)    \n     WHEN UMRMD_SETNO = 3 AND UMRMD_metercategory =3 THEN NVL( MDI_RESET_NO_SET3,0)    \n    WHEN UMRMD_SETNO = 4 AND UMRMD_metercategory =3 THEN NVL(MDI_RESET_NO_SET4,0)   \n     END RESET_NO ,  \n      UMRMD_PRESENTREADING , UMRMD_MULTIPLYINGFACTOR , UMRMD_PREVIOUSREADING , UMRMD_METERRANGE   \n   FROM TBL_MRDETAIL   \n  INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF  \n  INNER JOIN BILLING_BATCH_DATA ON CUSTOMER_ID = CUST_ID AND TO_CHAR(TO_date(BILLING_MONTH , 'YYYY-MM'),'YYYYMM') = " + m_bill_month + " \n" + "  INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF  \n" + "  INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID  \n" + "   WHERE UMRD_DOC_ID_REF = " + document_id + " AND UMRD_VERSION = " + Current_Version + " and ABS(CUST_STATUS) <> 2  \n" + "   AND  NVL(CUST_ISAMR,0) =  1   " + "  AND CUST_B_ID_REF =" + batch + "  and  OU_CODE = " + subd;
            if (!m_userDoc.pbl_bln_addNewTable("MR_TABLE_MDI", str_query_MDI)) {
               System.out.println("**** Error in adding new table AMR Import Utility");
               m_userDoc.pbl_vid_removeTable("MR_TABLE");
               return "RtnError: AMR Import Failure.";
            }

            int iterate = 0;
            if (!m_userDoc.pbl_bln_StartTransaction()) {
               return "RtnError: AMR Import Failure.";
            }

            while(m_userDoc.pbl_bln_isNextRowAvailable("MR_TABLE_MDI")) {
               int cust_id_ref = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "CUST_ID"));
               System.out.println("Customer id  is ==== " + cust_id_ref);
               int record2 = 0;
               double units_adv = (double)0.0F;
               double presentreading1 = (double)0.0F;
               int cust_id_ref2 = 0;
               int meterstatusSet1 = 0;
               int umrmd_id = 1;
               int reSetNo = 0;

               try {
                  cust_id_ref2 = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "CUSTOMER_ID"));
               } catch (Exception var43) {
                  cust_id_ref2 = 0;
               }

               try {
                  units_adv = Double.parseDouble(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "ADV_UNITS_SET_WISE"));
               } catch (Exception var42) {
                  cust_id_ref2 = 0;
               }

               try {
                  presentreading1 = Double.parseDouble(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "PRS_READING_SET_WISE"));
               } catch (Exception var41) {
                  presentreading1 = (double)0.0F;
               }

               try {
                  meterstatusSet1 = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "METER_STATUS_SET_WISE"));
               } catch (Exception var40) {
                  meterstatusSet1 = 0;
               }

               try {
                  umrmd_id = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "UMRMD_ID"));
               } catch (Exception var39) {
                  umrmd_id = 1;
               }

               try {
                  reSetNo = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "RESET_NO"));
               } catch (Exception var38) {
                  umrmd_id = 1;
               }

               System.out.println("Customer id  is ***********   " + cust_id_ref2);
               System.out.println("kwh1 is ***********   " + units_adv);
               System.out.println("presentreading1 is ***********   " + presentreading1);
               System.out.println("kwh_meterstatusSet1 is ***********   " + meterstatusSet1);
               System.out.println("kwh_meterstatusSet1 is ***********   " + reSetNo);
               update_query = "UPDATE TBL_MRMETERDETAIL \n  set   UMRMD_METERSTATUS = " + meterstatusSet1 + ", \n " + "    UMRMD_UNITSADVANCED =  " + units_adv + ", \n " + "    UMRMD_PRESENTREADING = " + presentreading1 + " , \n" + " UMRMD_RESETNO =  " + reSetNo + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE_MDI", "UMRMD_ID");
               if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                  System.out.println("Unsuccessfull\t" + update_query);
                  m_userDoc.pbl_bln_RollbackTransaction();
                  return "RtnError: AMR Import Failure.";
               }

               ++records;
               System.out.println(" total records ..............  " + records);
            }

            System.out.println(" total records ..............  " + records);
            m_userDoc.pbl_vid_removeTable("MR_TABLE");
            update_query = " update tbl_doc_index set DOC_ISPOSTED = 9  where DOC_ID = " + document_id;
            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: AMR Import Failure.";
            }

            if (status != 17) {
               update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
               update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + "," + -Current_Version + ",'MR Under Process (AMR IMPORT) RE IMPORT ',2,2)";
            } else {
               update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
               update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + ",0,'MR Under Process (AMR IMPORT)',2,2)";
            }

            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: AMR Import Failure.";
            }

            System.out.println(" Total Record  = " + int_counter + "  Iteration value is " + iterate);
            update_query = "DELETE FROM MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID = " + rec_id;
            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: AMR Import Failure.";
            }

            update_query = "insert into MR_MDI_K_TAB4 ( MR_K_TAB1_ID ,ISOVERLOOKED, \n PREV_RESETNO, \n METER_CAT, \n RESETNO, \n FEEDER, \n TARIFF, \n SANC_LOAD, \n CUSTOMER_ID, \n REF_NO, \n MF,METER_SEQ, \n METER_RANGE, \n PRE_METER_STATUS,  \n PRE_METER_READING, \n CORRES_MONTH_UNITS, \n ISACTIVE, \n CREATED, \n CREATEDBY, \n UPDATED, \n UPDATEDBY, \n AD_CLIENT_ID, \n AD_ORG_ID, \n METER_STATUS, \n PRES_MR, \n UNITS_ADVANCED, \n UNITS_TOBE_BILLED, \n  MR_MDI_K_TAB4_id, \n CUST_STATUS, \n REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS)";
            update_query = update_query + " select   \n " + rec_id + ", \n " + " CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END, \n " + " NVL(UMRMD_PREVIOUS_RESETNO,0), \n " + " case when umrmd_metercategory = 3 then 0 else umrmd_metercategory end, \n " + " UMRMD_RESETNO, \n " + " LPAD(f_code,6,0), \n " + " LPAD(trf_code,2,0), \n " + " cust_load, \n " + " cust_id, \n " + " (LPAD(b_no,2,0)  ||'-'|| ou_code ||'-'||LPAD(cust_consumerno,7,0)), \n " + " UMRMD_MULTIPLYINGFACTOR, \n " + " UMRMD_SETNO, \n " + " UMRMD_METERRANGE as meterRange, \n " + " UMRMD_PREVOUSMETERSTATUS as prev_meter_status, \n " + " UMRMD_PREVIOUSREADING,  \n " + " UMRMD_CORRESPONDINGMONTHUNITS, \n " + " CASE WHEN UMRD_CUSTOMERSTATUS in (-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1 THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0, \n " + " CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END, \n " + " umrmd_presentreading, \n " + " umrmd_unitsadvanced, \n " + " UMRMD_UNITSTOBEBILLED, \n " + " umrmd_id, \n " + " UMRD_CUSTOMERSTATUS, \n " + " MR_K_TAB2_ID.NEXTVAL,UMRMD_VOLTSPHASEWIRES,UMRMD_PREVIOUSMONTHUNITS  ";
            update_query = update_query + " from  tbl_md_customers ";
            update_query = update_query + " ";
            update_query = update_query + " inner join tbl_md_batches on  b_id = cust_b_id_ref and b_no =  " + batch + " ";
            update_query = update_query + " inner join tbl_md_operationunits on ou_id = cust_ou_id_ref and ou_CODE = " + subd + " ";
            update_query = update_query + " inner join tbl_mrdetail on umrd_cust_id_ref = cust_id and umrd_doc_id_ref = " + document_id + " inner join tbl_mrmeterdetail on umrd_id=umrmd_umrd_id_ref inner " + "join tbl_doc_index on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION ";
            update_query = update_query + " inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on UMRMD_F_ID_REF = f_id ";
            if (int_doct_id == 5) {
               update_query = update_query + " Where cust_connectiontype = 2";
               update_query = update_query + " and NVL(UMRMD_METERSTATUS,0) in (0,4,5,6,7,8,9)";
            } else if (int_doct_id == 6) {
               update_query = update_query + " Where cust_connectiontype='3'";
               update_query = update_query + " and NVL(UMRMD_METERSTATUS,0) in (0,4,5,6,7,8,9) ";
            }

            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: AMR Import Failure.";
            }
         } catch (Exception e) {
            try {
               bin.close();
            } catch (IOException e1) {
               e1.printStackTrace();
            }

            System.out.println("Exception " + e);
            return "RtnError: " + e;
         }

         if (!m_userDoc.pbl_bln_CommitTransaction()) {
            System.out.println("******** Error in commiting oracle connection ");
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: AMR Import Failure.";
         }

         System.out.println("  Transaction commit successfull .......................  ");
         System.out.println("  Transaction commit successfull .......................  ");
         System.out.println("  Transaction commit successfull .......................  ");
         System.out.println("  Transaction commit successfull .......................  ");
         System.out.println("  Transaction commit successfull .......................  ");
      }

      m_userDoc = new pbl_cls_Document();
      if (int_doct_id == 4) {
         System.out.println("{ ? = call FNC_RECONCILE_MR (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
         String str_return = m_userDoc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR(" + rec_id + "," + document_id + "," + int_doct_id + ") }");
         if (!str_return.equals("1")) {
            System.out.println("AMR not Reconcile");
            return "RtnError: Reconcilation Failure\n" + str_return;
         }
      } else {
         System.out.println("{ ? = call FNC_RECONCILE_MR_MDI (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
         if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI(" + rec_id + "," + document_id + "," + int_doct_id + ") }")) {
            System.out.println("MR not Reconcile");
            return "RtnError: Reconcilation Failure";
         }
      }

      m_userDoc = new pbl_cls_Document();
      if (!m_userDoc.pbl_bln_StartTransaction()) {
         System.out.println("Transaction not started.------>pbl_vid_generateMRPreEnter()");
         return "RtnError: Provisional Reconciliation Failure (Import MR).";
      } else if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_PRO_MR(" + document_id + "," + rec_id + ") }")) {
         m_userDoc.pbl_bln_RollbackTransaction();
         return "RtnError: Provisional Reconciliation Failure.";
      } else {
         if (m_userDoc.pbl_bln_CommitTransaction()) {
            System.out.println("CommitTransaction");
         } else if (m_userDoc.pbl_bln_RollbackTransaction()) {
            System.out.println("RollbackTransaction");
            return "RtnError: Provisional Reconciliation Failure.";
         }

         System.out.println("Again Reconcilation ........... ");
         m_userDoc = new pbl_cls_Document();
         if (int_doct_id == 4) {
            System.out.println("2nd time in IF  condition ........... ");
            System.out.println("{ ? = call FNC_RECONCILE_MR (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            String str_return = m_userDoc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR(" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            if (!str_return.equals("1")) {
               System.out.println("MR not Reconcile");
               return "RtnError: Reconcilation Failure\n" + str_return;
            }
         } else {
            System.out.println("2nd time in else  condition ........... ");
            System.out.println("{ ? = call FNC_RECONCILE_MR_MDI (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI(" + rec_id + "," + document_id + "," + int_doct_id + ") }")) {
               System.out.println("MR not Reconcile");
               return "RtnError: Reconcilation Failure";
            }
         }

         return records + " Records Of MR Import SuccessFully  .... ";
      }
   }

   public String pbl_getPath_For_Division() {
      try {
         String dir = "c:\\";
         File uploaded = CmWebFile.upload("CIBS (Select File)"); // iDempiere: was JFileChooser
         int returnVal = -1;
         returnVal = uploaded == null ? 1 : 0;
         if (returnVal != 0) {
            System.out.println("Enter Here ==== " + returnVal);
            return "";
         } else {
            File selectedFile = uploaded;
            String str_path = selectedFile.getPath();
            System.out.println("File Path = " + str_path);
            String str_Name = selectedFile.getName();
            System.out.println(str_Name);
            return str_path;
         }
      } catch (Exception ex) {
         ex.printStackTrace();
         return "";
      }
   }

   public String pbl_str_GetFilePath() {
      try {
         String dir = "c:\\";
         File uploaded = CmWebFile.upload("CIBS (Select File)"); // iDempiere: was JFileChooser
         int returnVal = -1;
         returnVal = uploaded == null ? 1 : 0;
         if (returnVal != 0) {
            System.out.println("Enter Here ==== " + returnVal);
            return "";
         } else {
            File selectedFile = uploaded;
            String str_path = selectedFile.getPath();
            System.out.println("File Path = " + str_path);
            String str_Name = selectedFile.getName();
            System.out.println(str_Name);
            this.str_BatchNo = (String)str_Name.subSequence(1, 3);
            this.str_Subdiv_code = (String)str_Name.subSequence(3, 8);
            System.out.println("File Batch No. = " + this.str_BatchNo);
            System.out.println("File Sub division No. = " + this.str_Subdiv_code);
            int int_batch = 0;

            try {
               int_batch = Integer.parseInt(this.str_BatchNo);
            } catch (Exception var9) {
               int_batch = 0;
            }

            if (int_batch > 0 && int_batch <= 46) {
               System.out.println("Org file name = " + str_Name);
               System.out.println("I" + this.str_BatchNo + this.str_Subdiv_code + ".DAT");
               return str_path;
            } else {
               return "";
            }
         }
      } catch (Exception ex) {
         ex.printStackTrace();
         return "";
      }
   }

   public String pbl_str_GetFilePath_MM() {
      try {
         String dir = "c:\\";
         File uploaded = CmWebFile.upload("CIBS (Select File)"); // iDempiere: was JFileChooser
         int returnVal = -1;
         returnVal = uploaded == null ? 1 : 0;
         if (returnVal != 0) {
            System.out.println("Enter Here ==== " + returnVal);
            return "";
         } else {
            File selectedFile = uploaded;
            String str_path = selectedFile.getPath();
            System.out.println("File Path = " + str_path);
            return str_path;
         }
      } catch (Exception ex) {
         ex.printStackTrace();
         return "";
      }
   }

   public String pbl_str_GetFilePath_MDI() {
      try {
         System.out.println(" Function for MDI pbl_str_GetFilePath_MDI Is Call ");
         String dir = "c:\\";
         File uploaded = CmWebFile.upload("CIBS (Select File)"); // iDempiere: was JFileChooser
         int returnVal = -1;
         returnVal = uploaded == null ? 1 : 0;
         if (returnVal != 0) {
            System.out.println("Enter Here ==== " + returnVal);
            return "";
         } else {
            File selectedFile = uploaded;
            String str_path = selectedFile.getPath();
            System.out.println("File Path = " + str_path);
            String str_Name = selectedFile.getName();
            System.out.println("File Name is ......  " + str_Name);
            this.str_BatchNo = (String)str_Name.subSequence(13, 15);
            this.str_Subdiv_code = (String)str_Name.subSequence(6, 11);
            System.out.println("File Batch No. = " + this.str_BatchNo);
            System.out.println("File Sub division No. = " + this.str_Subdiv_code);
            int int_batch = 0;

            try {
               int_batch = Integer.parseInt(this.str_BatchNo);
            } catch (Exception var9) {
               int_batch = 0;
            }

            if (int_batch > 20 && int_batch <= 46) {
               System.out.println("Org file name = " + str_Name);
               System.out.println("I" + this.str_BatchNo + this.str_Subdiv_code + ".DAT");
               return str_path;
            } else {
               return "";
            }
         }
      } catch (Exception ex) {
         ex.printStackTrace();
         return "";
      }
   }

   public String copyData_ofTechlogix_DivWise(String Source) {
      System.out.println("Enter in This Method copyData_ofTechlogix_DivWise ");
      int int_counter = 0;
      BufferedReader bin = null;
      int int_counter1 = 0;
      BufferedReader bin1 = null;

      try {
         new FileInputStream(Source);
         FileReader freader = new FileReader(new File(Source));
         bin = new BufferedReader(freader);
         ArrayList<CustomerMRData> CustomerMR = new ArrayList();
         int count = 0;

         String b;
         while((b = bin.readLine()) != null) {
            ++count;
            if (count != 1) {
               b = b.replace(",,", ",0,");
               ++int_counter;
               CustomerMRData custMRReading = new CustomerMRData();
               String[] mrRecord = new String[33];
               int index = 0;
               int c = 0;

               for(StringTokenizer st = new StringTokenizer(b, ","); st.hasMoreTokens(); ++c) {
                  mrRecord[index++] = st.nextToken();
               }

               if (c != 33) {
                  return "RtnError: Values of Any Record Is Not Equal TO Required Values .. " + c;
               }

               if (mrRecord[0].length() == 13) {
                  mrRecord[0] = "0" + mrRecord[0];
               } else {
                  mrRecord[0] = mrRecord[0];
               }

               custMRReading.setRef(mrRecord[0]);
               custMRReading.setBatchNo(mrRecord[0].substring(0, 2));
               custMRReading.setSubdivNo(mrRecord[0].substring(2, 7));
               custMRReading.setConsumerNo(mrRecord[0].substring(7, 14));
               custMRReading.setKwhStatusSet_1(Double.parseDouble(mrRecord[1]));
               custMRReading.setKwhReadingSet_1(Double.parseDouble(mrRecord[2]));
               custMRReading.setKvarhStatusSet_1(Double.parseDouble(mrRecord[3]));
               custMRReading.setKvarhReadingSet_1(Double.parseDouble(mrRecord[4]));
               custMRReading.setMDIStatusSet_1(Double.parseDouble(mrRecord[5]));
               custMRReading.setMDIReadingSet_1(Double.parseDouble(mrRecord[6]));
               custMRReading.setMDIChargedSet_1(Double.parseDouble(mrRecord[7]));
               custMRReading.setMDIResetNoSet_1(Double.parseDouble(mrRecord[8]));
               custMRReading.setKwhStatusSet_2(Double.parseDouble(mrRecord[9]));
               custMRReading.setKwhReadingSet_2(Double.parseDouble(mrRecord[10]));
               custMRReading.setKvarhStatusSet_2(Double.parseDouble(mrRecord[11]));
               custMRReading.setKvarhReadingSet_2(Double.parseDouble(mrRecord[12]));
               custMRReading.setMDIStatusSet_2(Double.parseDouble(mrRecord[13]));
               custMRReading.setMDIReadingSet_2(Double.parseDouble(mrRecord[14]));
               custMRReading.setMDIChargedSet_2(Double.parseDouble(mrRecord[15]));
               custMRReading.setMDIResetNoSet_2(Double.parseDouble(mrRecord[16]));
               custMRReading.setKwhStatusSet_3(Double.parseDouble(mrRecord[17]));
               custMRReading.setKwhReadingSet_3(Double.parseDouble(mrRecord[18]));
               custMRReading.setKvarhStatusSet_3(Double.parseDouble(mrRecord[19]));
               custMRReading.setKvarhReadingSet_3(Double.parseDouble(mrRecord[20]));
               custMRReading.setMDIStatusSet_3(Double.parseDouble(mrRecord[21]));
               custMRReading.setMDIReadingSet_3(Double.parseDouble(mrRecord[22]));
               custMRReading.setMDIChargedSet_3(Double.parseDouble(mrRecord[23]));
               custMRReading.setMDIResetNoSet_3(Double.parseDouble(mrRecord[24]));
               custMRReading.setKwhStatusSet_4(Double.parseDouble(mrRecord[25]));
               custMRReading.setKwhReadingSet_4(Double.parseDouble(mrRecord[26]));
               custMRReading.setKvarhStatusSet_4(Double.parseDouble(mrRecord[27]));
               custMRReading.setKvarhReadingSet_4(Double.parseDouble(mrRecord[28]));
               custMRReading.setMDIStatusSet_4(Double.parseDouble(mrRecord[29]));
               custMRReading.setMDIReadingSet_4(Double.parseDouble(mrRecord[30]));
               custMRReading.setMDIChargedSet_4(Double.parseDouble(mrRecord[31]));
               custMRReading.setMDIResetNoSet_4(Double.parseDouble(mrRecord[32]));
               CustomerMR.add(custMRReading);
            }
         }

         bin.close();

         for(CustomerMRData mr : CustomerMR) {
            this.div_importData.put(mr.getRef(), mr);
         }
      } catch (IOException e) {
         e.printStackTrace();
      }

      return "";
   }

   public boolean loadDataForMRKeyPunch(pbl_cls_Document p_doc_userData, int int_batch_no, int int_subdiv, int int_doc_type, String str_doc_type, int int_doc_id, int int_doc_status, int rec_id) {
      String str_query = "";
      String p_str_tab1 = "MR_K_TAB1";
      String p_str_tab2 = "MR_K_TAB2";
      String p_str_tab4 = "MR_MDI_K_TAB4";
      String p_str_tab3 = "MR_K_TAB3";
      if (!p_doc_userData.pbl_bln_StartTransaction()) {
         return false;
      } else {
         try {
            int int_records = 0;
            int int_records_entered = 0;
            int int_exp = 0;
            int int_total_units = 0;
            str_query = "SELECT UMRM_NOOFMRRECORDS,UMRM_MRRECORDSENTERED,UMRM_NOOFEXCEPTIONS,UMRM_TOTALUNITS, NVL(UMRM_TOTALMDI ,0) UMRM_TOTALMDI, NVL(UMRM_TOTALKVARH ,0) UMRM_TOTALKVARH FROM TBL_MRMASTER WHERE UMRM_DOC_ID_REF=" + int_doc_id + " AND UMRM_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = " + int_doc_id + ") ";
            p_doc_userData.prt_vid_setQuery(str_query);

            try {
               int_records = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
            } catch (Exception var28) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            try {
               int_records_entered = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
            } catch (Exception var27) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            try {
               int_exp = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(3));
            } catch (Exception var26) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            try {
               int_total_units = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(4));
            } catch (Exception var25) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            int int_total_mdi;
            try {
               int_total_mdi = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(5));
            } catch (Exception var24) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            int int_total_kvarh;
            try {
               int_total_kvarh = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(6));
            } catch (Exception var23) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            str_query = "select billcyc_month as month from tbl_md_billingcycles where billcyc_id=(select doc_billcyc_id_ref from tbl_doc_index where doc_id=" + int_doc_id + ") ";
            p_doc_userData.prt_vid_setQuery(str_query);
            String billing_cycle = p_doc_userData.pbl_bln_executeQuery(1);
            if (billing_cycle == "") {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->current month date not exist");
               return false;
            }

            int int_tab1_id = rec_id;
            str_query = "delete from  " + p_str_tab2 + " where " + p_str_tab1 + "_ID = " + rec_id;
            p_doc_userData.prt_vid_setQuery(str_query);
            if (!p_doc_userData.pbl_bln_executeQuery()) {
               return false;
            }

            str_query = "delete from " + p_str_tab4 + " where " + p_str_tab1 + "_ID = " + rec_id;
            p_doc_userData.prt_vid_setQuery(str_query);
            if (!p_doc_userData.pbl_bln_executeQuery()) {
               return false;
            }

            str_query = "delete from " + p_str_tab3 + " where " + p_str_tab1 + "_ID = " + rec_id;
            p_doc_userData.prt_vid_setQuery(str_query);
            if (!p_doc_userData.pbl_bln_executeQuery()) {
               return false;
            }

            if (p_str_tab3.equalsIgnoreCase("MR_VD_TAB3")) {
               str_query = "insert into  " + p_str_tab3 + " ( MR_VD_TAB1_ID,SHOW_EXCEPTIONS_ONLY, FINALIZE_MR, ALLOW_EDIT, PRINT,  MR_VD_TAB3_ID, ISACTIVE ,  CREATED,  CREATEDBY,  UPDATED,  UPDATEDBY,  AD_CLIENT_ID,  AD_ORG_ID ) ";
               str_query = str_query + "values(" + rec_id + ",'N', (CASE WHEN " + int_doc_status + "= 3 THEN 'Y' ELSE 'N' END),(CASE WHEN " + int_doc_status + "= 3 THEN 'Y' ELSE 'N' END),'',MR_VD_TAB3_ID.NEXTVAL, 'Y', sysdate, 0, sysdate, 0, 0, 0)";
            } else {
               str_query = "insert into  " + p_str_tab3 + " (MR_K_TAB1_ID, SHOW_EXCEPTIONS_ONLY, SUBMIT, SAVE, PRINT, RECONCILE, MR_K_TAB3_ID, ISACTIVE ,  CREATED,  CREATEDBY,  UPDATED,  UPDATEDBY,  AD_CLIENT_ID,  AD_ORG_ID, IMPORT ) ";
               str_query = str_query + "values(" + rec_id + ",'N', '','','','',MR_K_TAB3_ID.NEXTVAL, 'Y', sysdate, 0, sysdate, 0, 0, 0, CASE WHEN " + int_subdiv + "=11211 AND " + int_doc_status + "=17 THEN 'Y' ELSE 'N' END)";
            }

            p_doc_userData.prt_vid_setQuery(str_query);
            if (!p_doc_userData.pbl_bln_executeQuery()) {
               return false;
            }

            str_query = "insert into  " + p_str_tab1 + " ( BILLING_CYCLE, BATCHNO, SUBDIV , TYPE, ISACTIVE, CREATED, CREATEDBY, UPDATED, UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,NO_OF_RECORDS,RECORDS_ENTERED,NO_OF_EXCEPTIONS,TOTAL_UNITS,TOTAL_MDI,TOTAL_KVARH, DOC_ID, " + p_str_tab1 + "_ID,ACR_DOC_ID_REF) ";
            str_query = str_query + "values(to_char(to_date('" + billing_cycle + "','yyyy-mm-dd'),'Month yyyy')," + int_batch_no + ", " + int_subdiv + ",'" + str_doc_type + "','Y',sysdate,0,sysdate,0,0,0," + int_records + "," + int_records_entered + "," + int_exp + "," + int_total_units + ", " + int_total_mdi + ", " + int_total_kvarh + ", " + int_doc_id + ", " + rec_id + "," + int_doc_id + ")";
            p_doc_userData.prt_vid_setQuery(str_query);
            if (!p_doc_userData.pbl_bln_executeQuery()) {
               return false;
            }

            str_query = "insert into " + p_str_tab2 + " (" + p_str_tab1 + "_id," + "ISOVERLOOKED," + "FEDER," + "TARIF," + "SANC_LOAD," + "CUSTOMER_ID," + "REF_NO," + "MF," + "METER_SEQ," + "METER_RANGE," + "PRE_METER_STATUS," + "PRE_METER_READING," + "CORRES_MONTH_UNITS," + "ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID," + "METER_STATUS," + "PRES_MR," + "UNITS_ADVANCED," + "UNITS_TOBE_BILLED," + p_str_tab2 + "_id," + "CUST_STATUS," + "REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS,LOCKTIMEREAD) ";
            str_query = str_query + " select  " + rec_id + "," + " CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END ," + " LPAD(f_code,6,0)," + " LPAD(trf_code,2,0)," + " cust_load," + " cust_id," + " (LPAD(b_no,2,0)  ||'-'|| ou_code ||'-'||LPAD(cust_consumerno,7,0))," + " UMRMD_MULTIPLYINGFACTOR," + " UMRMD_SETNO," + " UMRMD_METERRANGE as meterRange," + " UMRMD_PREVOUSMETERSTATUS as prev_meter_status," + " UMRMD_PREVIOUSREADING, " + " UMRMD_CORRESPONDINGMONTHUNITS, " + " CASE WHEN UMRD_CUSTOMERSTATUS in(-3,-2,2)  THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0," + " CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END," + " umrmd_presentreading," + " umrmd_unitsadvanced," + " UMRMD_UNITSTOBEBILLED," + " umrmd_id," + " UMRD_CUSTOMERSTATUS," + p_str_tab2.toUpperCase() + "_ID.NEXTVAL,CUST_ISWAPDAEMPLOYEE,UMRMD_PREVIOUSMONTHUNITS,UMRMD_LOCKTIMEREAD  ";
            str_query = str_query + " from  tbl_md_customers ";
            str_query = str_query + " inner join tbl_md_batches on  b_id = cust_b_id_ref and b_no = " + int_batch_no + " ";
            str_query = str_query + " inner join tbl_md_operationunits on ou_id = cust_ou_id_ref and ou_code  = " + int_subdiv;
            str_query = str_query + " inner join tbl_mrdetail on umrd_cust_id_ref = cust_id and umrd_doc_id_ref = " + int_doc_id + " inner join tbl_mrmeterdetail on umrd_id=umrmd_umrd_id_ref  inner join tbl_doc_index on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION  ";
            str_query = str_query + " inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on  UMRMD_F_ID_REF = f_id ";
            str_query = str_query + " Where cust_connectiontype=1 ";
            str_query = str_query + " and NVL(UMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9) ";
            p_doc_userData.prt_vid_setQuery(str_query);
            if (!p_doc_userData.pbl_bln_executeQuery()) {
               return false;
            }

            String tab_val = p_str_tab2;
            str_query = "select umrmd_id,TO_STRING(CAST(COLLECT(UMRE_ERR_ID_REF) AS number_7_2_ntt)) AS Errors,TO_VSTRING(CAST(COLLECT(UMRE_ERR_DISCRIPTION) AS varchar2_ntt)) AS ERR_DESC  from tbl_mrdetail  inner join tbl_doc_index on doc_id = umrd_doc_id_ref AND umrd_version = doc_currentversion  inner join tbl_mrmeterdetail on  UMRMD_UMRD_ID_REF =umrd_id   inner join tbl_mrerrors on UMRE_UMRMD_ID_REF = umrmd_id where  doc_id = " + int_doc_id + " group by umrmd_id ";
            p_doc_userData.pbl_bln_addNewTable("TErrors", str_query);

            while(p_doc_userData.pbl_bln_isNextRowAvailable("TErrors")) {
               if (str_doc_type.trim().equalsIgnoreCase("General")) {
               }

               str_query = "update " + tab_val + " set EXCEPTIONS = '" + p_doc_userData.pbl_str_getData("TErrors", "Errors") + "', ERR_DISC = '" + p_doc_userData.pbl_str_getData("TErrors", "ERR_DESC") + "'  where " + tab_val + "_ID =" + p_doc_userData.pbl_str_getData("TErrors", "umrmd_id") + " and " + p_str_tab1 + "_id = " + int_tab1_id;
               p_doc_userData.prt_vid_setQuery(str_query);
               if (!p_doc_userData.pbl_bln_executeQuery()) {
                  return false;
               }
            }
         } catch (Exception e) {
            System.out.println("Error in DB connection in ********** prv_bln_ViewDetail_KeyPunch()\n");
            e.printStackTrace();
            return false;
         }

         if (!p_doc_userData.pbl_bln_CommitTransaction()) {
            System.out.println("******** Error in commiting oracle connection ");
            p_doc_userData.pbl_bln_RollbackTransaction();
            return false;
         } else {
            return true;
         }
      }
   }

   public String divWise_ImportData(Hashtable<String, CustomerMRData> MR_Data, int document_id, int rec_id, pbl_cls_Document m_userDoc, int batch, int subd, int m_int_UserID, int m_int_OU_ID, int int_doct_id, int status, int Current_version) {
      String update_query = "";

      try {
         String str_qry = " SELECT  LPAD(CUST_B_ID_REF,2,0)||OU_CODE||LPAD(CUST_CONSUMERNO,7,0) REF_NO , \n \t\t\tCUST_B_ID_REF, \n \t\t\tOU_CODE, \n \t\t\tLPAD(CUST_CONSUMERNO,7,0) CUST_CONSUMERNO, \n \t\t\tUMRMD_ID, \n \t\t\tUMRD_ID, \n \t\t\tUMRMD_SETNO , UMRMD_metercategory , \t\t\tUMRMD_PRESENTREADING , UMRMD_MULTIPLYINGFACTOR , UMRMD_PREVIOUSREADING , UMRMD_METERRANGE \n \t\tFROM TBL_MRDETAIL  \n \t\tINNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n \t\tINNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n \t\tINNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n \t\tWHERE UMRD_DOC_ID_REF = " + document_id + " AND UMRD_VERSION = " + Current_version + " AND ABS(CUST_STATUS) <> 2 AND \n " + "       CUST_B_ID_REF =" + batch + " and  OU_CODE = " + subd;
         if (!m_userDoc.pbl_bln_addNewTable("MR_TABLE", str_qry)) {
            System.out.println("**** Error in adding new table MR Import Utility");
            m_userDoc.pbl_vid_removeTable("MR_TABLE");
            return "RtnError: MR Import Failure.";
         }

         int iterate = 0;
         if (!m_userDoc.pbl_bln_StartTransaction()) {
            return "RtnError: MR Import Failure.";
         }

         while(m_userDoc.pbl_bln_isNextRowAvailable("MR_TABLE")) {
            String ref_no = m_userDoc.pbl_str_getData("MR_TABLE", "REF_NO");
            System.out.println("Consumer no is ==== " + ref_no);
            if (MR_Data.containsKey(ref_no)) {
               ++iterate;
               CustomerMRData mr = (CustomerMRData)MR_Data.get(ref_no);
               int meterRange = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_METERRANGE"));
               double mf = Double.parseDouble(m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_MULTIPLYINGFACTOR"));
               double previous_read = Double.parseDouble(m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_PREVIOUSREADING"));
               double unit_advance = (double)0.0F;
               if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("1") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("1") && mr.getRef().equals(ref_no)) {
                  double present_Read = mr.getKwhReadingSet_1();
                  if (batch > 0 && batch <= 20) {
                     if (mr.getKwhStatusSet_1() != (double)0.0F && mr.getKwhStatusSet_1() != (double)4.0F && mr.getKwhStatusSet_1() != (double)6.0F && mr.getKwhStatusSet_1() != (double)8.0F) {
                        if (mr.getKwhStatusSet_1() == (double)7.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        present_Read = mr.getKwhReadingSet_1();
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (batch > 20) {
                     if (mr.getKwhStatusSet_1() != (double)0.0F && mr.getKwhStatusSet_1() != (double)4.0F && mr.getKwhStatusSet_1() != (double)8.0F) {
                        if (mr.getKwhStatusSet_1() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("1") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("2") && mr.getRef().equals(ref_no)) {
                  double present_Read = mr.getKvarhReadingSet_1();
                  if (batch > 20) {
                     if (mr.getKvarhStatusSet_1() != (double)0.0F && mr.getKvarhStatusSet_1() != (double)4.0F && mr.getKvarhStatusSet_1() != (double)8.0F) {
                        if (mr.getKvarhStatusSet_1() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else {
                     update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("1") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("3") && mr.getRef().equals(ref_no)) {
                  update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getMDIStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + mr.getMDIChargedSet_1() + " , \n" + " \t\tUMRMD_RESETNO  = " + mr.getMDIResetNoSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getMDIReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("2") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("1") && mr.getRef().equals(ref_no)) {
                  double present_Read = mr.getKwhReadingSet_2();
                  if (batch > 0 && batch <= 20) {
                     if (mr.getKwhStatusSet_2() != (double)0.0F && mr.getKwhStatusSet_2() != (double)4.0F && mr.getKwhStatusSet_2() != (double)6.0F && mr.getKwhStatusSet_2() != (double)8.0F) {
                        if (mr.getKwhStatusSet_2() == (double)7.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (batch > 20) {
                     if (mr.getKwhStatusSet_2() != (double)0.0F && mr.getKwhStatusSet_2() != (double)4.0F && mr.getKwhStatusSet_2() != (double)8.0F) {
                        if (mr.getKwhStatusSet_2() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("2") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("2") && mr.getRef().equals(ref_no)) {
                  double present_Read = mr.getKvarhReadingSet_2();
                  if (batch > 20) {
                     if (mr.getKvarhStatusSet_2() != (double)0.0F && mr.getKvarhStatusSet_2() != (double)4.0F && mr.getKvarhStatusSet_2() != (double)8.0F) {
                        if (mr.getKvarhStatusSet_2() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else {
                     update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("2") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("3") && mr.getRef().equals(ref_no)) {
                  update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getMDIStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + mr.getMDIChargedSet_2() + " , \n" + " \t\tUMRMD_RESETNO  = " + mr.getMDIResetNoSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getMDIReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("3") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("1") && mr.getRef().equals(ref_no)) {
                  double present_Read = mr.getKwhReadingSet_3();
                  if (batch > 0 && batch <= 20) {
                     if (mr.getKwhStatusSet_3() != (double)0.0F && mr.getKwhStatusSet_3() != (double)4.0F && mr.getKwhStatusSet_3() != (double)6.0F && mr.getKwhStatusSet_3() != (double)8.0F) {
                        if (mr.getKwhStatusSet_3() == (double)7.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (batch > 20) {
                     if (mr.getKwhStatusSet_3() != (double)0.0F && mr.getKwhStatusSet_3() != (double)4.0F && mr.getKwhStatusSet_3() != (double)8.0F) {
                        if (mr.getKwhStatusSet_3() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("3") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("2") && mr.getRef().equals(ref_no)) {
                  double present_Read = mr.getKvarhReadingSet_3();
                  if (batch > 20) {
                     if (mr.getKvarhStatusSet_3() != (double)0.0F && mr.getKvarhStatusSet_3() != (double)4.0F && mr.getKvarhStatusSet_3() != (double)8.0F) {
                        if (mr.getKvarhStatusSet_3() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else {
                     update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("3") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("3") && mr.getRef().equals(ref_no)) {
                  update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getMDIStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + mr.getMDIChargedSet_3() + " , \n" + " \t\tUMRMD_RESETNO  = " + mr.getMDIResetNoSet_3() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getMDIReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("4") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("1") && mr.getRef().equals(ref_no)) {
                  double present_Read = mr.getKwhReadingSet_4();
                  if (batch > 0 && batch <= 20) {
                     System.out.print("batch no = " + batch);
                     if (mr.getKwhStatusSet_4() != (double)0.0F && mr.getKwhStatusSet_4() != (double)4.0F && mr.getKwhStatusSet_4() != (double)6.0F && mr.getKwhStatusSet_4() != (double)8.0F) {
                        if (mr.getKwhStatusSet_4() == (double)7.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else if (batch > 20) {
                     System.out.print("batch no = " + batch);
                     if (mr.getKwhStatusSet_4() != (double)0.0F && mr.getKwhStatusSet_4() != (double)4.0F && mr.getKwhStatusSet_4() != (double)8.0F) {
                        if (mr.getKwhStatusSet_4() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("4") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("2") && mr.getRef().equals(ref_no)) {
                  double present_Read = mr.getKvarhReadingSet_4();
                  if (batch > 20) {
                     System.out.print("batch no = " + batch);
                     if (mr.getKvarhStatusSet_4() != (double)0.0F && mr.getKvarhStatusSet_4() != (double)4.0F && mr.getKvarhStatusSet_4() != (double)8.0F) {
                        if (mr.getKvarhStatusSet_4() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else {
                     update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("4") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("3") && mr.getRef().equals(ref_no)) {
                  update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getMDIStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + mr.getMDIChargedSet_4() + " , \n" + " \t\tUMRMD_RESETNO  = " + mr.getMDIResetNoSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getMDIReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               }

               ++iterate;
            }
         }

         System.out.println("Total Records Against This Document " + document_id + " Of This Subdivision " + subd + " And Batch " + batch + " are " + iterate);
         m_userDoc.pbl_vid_removeTable("MR_TABLE");
         if (status != 17) {
            update_query = " update tbl_doc_index set DOC_ISPOSTED = 9  where DOC_ID = " + document_id;
         } else {
            update_query = " update tbl_doc_index set DOC_ISPOSTED = 9 where DOC_ID = " + document_id;
         }

         if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
            System.out.println("Unsuccessfull\t" + update_query);
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }

         System.out.println("Status = " + status);
         if (status != 17) {
            update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
            update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + "," + -Current_version + ",'MR Under Process (TECHLOGIX IMPORT) RE IMPORT ',2,2)";
         } else {
            update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
            update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + ",0,'MR Under Process (TECHLOGIX IMPORT)',2,2)";
         }

         if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
            System.out.println("Unsuccessfull\t" + update_query);
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }

         update_query = "DELETE FROM MR_K_TAB2 WHERE MR_K_TAB1_ID = " + rec_id;
         if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
            System.out.println("Unsuccessfull\t" + update_query);
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }

         update_query = "INSERT INTO MR_K_TAB2 ( \n MR_K_TAB1_ID, \n ISOVERLOOKED, \n FEDER, \n TARIF, \n SANC_LOAD, \n CUSTOMER_ID, \n REF_NO, \n MF, \n METER_SEQ, \n METER_RANGE, \n PRE_METER_STATUS, \n PRE_METER_READING, \n CORRES_MONTH_UNITS, \n ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID, \n METER_STATUS, \n PRES_MR, \n UNITS_ADVANCED, \n UNITS_TOBE_BILLED, \n MR_K_TAB2_ID, \n CUST_STATUS, \n REC_ID, \n CUST_ISWAPDAEMPLOYEE, \n PRV_MONTH_UNITS, \n LOCKTIMEREAD)  \n SELECT  " + rec_id + ", \n" + " 'N' , \n" + "  LPAD(F_CODE,6,0), \n" + "  LPAD(TRF_CODE,2,0), \n" + "  CUST_LOAD, \n" + "  CUST_ID, \n" + "  (LPAD(B_NO,2,0)  ||'-'|| OU_CODE ||'-'||LPAD(CUST_CONSUMERNO,7,0)), \n" + "  UMRMD_MULTIPLYINGFACTOR, \n" + "  UMRMD_SETNO, \n" + "  UMRMD_METERRANGE AS METERRANGE, \n" + "  UMRMD_PREVOUSMETERSTATUS AS PREV_METER_STATUS, \n" + "  UMRMD_PREVIOUSREADING,  \n" + "  UMRMD_CORRESPONDINGMONTHUNITS, \n" + "  CASE WHEN UMRD_CUSTOMERSTATUS IN(-3,-2,2)  THEN 'N' ELSE 'Y' END,SYSDATE,0,SYSDATE,0,0,0, \n" + "  CASE WHEN UMRMD_METERSTATUS = 0 THEN '' ELSE TO_CHAR(UMRMD_METERSTATUS) END, \n" + "  UMRMD_PRESENTREADING, \n" + "  UMRMD_UNITSADVANCED, \n" + "  UMRMD_UNITSTOBEBILLED, \n" + "  UMRMD_ID, \n" + "  UMRD_CUSTOMERSTATUS, \n" + "  MR_K_TAB2_ID.NEXTVAL, \n" + "  CUST_ISWAPDAEMPLOYEE, \n" + "  UMRMD_PREVIOUSMONTHUNITS, \n" + "  UMRMD_LOCKTIMEREAD \n" + " FROM  TBL_MRDETAIL  \n" + " INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n" + " INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF  \n" + " INNER JOIN TBL_MD_BATCHES ON  B_ID = CUST_B_ID_REF  \n" + " INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + " INNER JOIN TBL_MRMETERDETAIL ON UMRD_ID=UMRMD_UMRD_ID_REF   \n" + " INNER JOIN TBL_MD_FEEDERS  ON  UMRMD_F_ID_REF = F_ID \n" + " WHERE UMRD_DOC_ID_REF = " + document_id + "  \n" + " \tAND UMRD_VERSION = " + Current_version + " \n" + " \tAND NVL(UMRMD_METERSTATUS,0) IN (0,1,2,3,4,5,6,7,8,9) ";
         if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
            System.out.println("Unsuccessfull\t" + update_query);
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }
      } catch (Exception e) {
         System.out.println("Exception " + e);
         return "RtnError: " + e;
      }

      if (!m_userDoc.pbl_bln_CommitTransaction()) {
         System.out.println("******** Error in commiting oracle connection ");
         m_userDoc.pbl_bln_RollbackTransaction();
         return "RtnError: MR Import Failure.";
      } else {
         m_userDoc = new pbl_cls_Document();
         if (int_doct_id == 4) {
            System.out.println("{ ? = call FNC_RECONCILE_MR (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            String str_return = m_userDoc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR(" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            if (!str_return.equals("1")) {
               System.out.println("MR not Reconcile");
               return "RtnError: Reconcilation Failure";
            }
         } else {
            System.out.println("{ ? = call FNC_RECONCILE_MR_MDI (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI(" + rec_id + "," + document_id + "," + int_doct_id + ") }")) {
               System.out.println("MR not Reconcile");
               return "RtnError: Reconcilation Failure";
            }
         }

         m_userDoc = new pbl_cls_Document();
         if (!m_userDoc.pbl_bln_StartTransaction()) {
            System.out.println("Transaction not started.------>pbl_vid_generateMRPreEnter()");
            return "RtnError: Provisional Reconciliation Failure (Import MR).";
         } else if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_PRO_MR(" + document_id + "," + rec_id + ") }")) {
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: Provisional Reconciliation Failure.";
         } else {
            if (m_userDoc.pbl_bln_CommitTransaction()) {
               System.out.println("CommitTransaction");
            } else if (m_userDoc.pbl_bln_RollbackTransaction()) {
               System.out.println("RollbackTransaction");
               return "RtnError: Provisional Reconciliation Failure.";
            }

            System.out.println("Again Reconcilation ........... ");
            m_userDoc = new pbl_cls_Document();
            if (int_doct_id == 4) {
               System.out.println("2nd time in IF  condition ........... ");
               System.out.println("{ ? = call FNC_RECONCILE_MR (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
               String str_return = m_userDoc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR(" + rec_id + "," + document_id + "," + int_doct_id + ") }");
               if (!str_return.equals("1")) {
                  System.out.println("MR not Reconcile");
                  return "RtnError: Reconcilation Failure";
               }
            } else {
               System.out.println("2nd time in else  condition ........... ");
               System.out.println("{ ? = call FNC_RECONCILE_MR_MDI (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
               if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI(" + rec_id + "," + document_id + "," + int_doct_id + ") }")) {
                  System.out.println("MR not Reconcile");
                  return "RtnError: Reconcilation Failure";
               }
            }

            return " MR Records SuccessFully Imported .... ";
         }
      }
   }

   public String copyData_ofTechlogix(String Source, int document_id, int rec_id, pbl_cls_Document m_userDoc, int batch, int subd, int m_int_UserID, int m_int_OU_ID, int int_doct_id, int Current_Version, int status) {
      int records = 1;
      String update_query = "";
      Hashtable<String, CustomerMRData> MR_table = new Hashtable();
      int int_counter = 0;
      BufferedReader bin = null;

      try {
         new FileInputStream(Source);
         FileReader freader = new FileReader(new File(Source));
         bin = new BufferedReader(freader);
         ArrayList<CustomerMRData> CustomerMR = new ArrayList();
         int count = 0;

         String b;
         while((b = bin.readLine()) != null) {
            ++count;
            if (count != 1) {
               b = b.replace(",,", ",0,");
               ++int_counter;
               CustomerMRData custMRReading = new CustomerMRData();
               String[] mrRecord = new String[33];
               int index = 0;
               int c = 0;

               for(StringTokenizer st = new StringTokenizer(b, ","); st.hasMoreTokens(); ++c) {
                  mrRecord[index++] = st.nextToken();
               }

               if (c != 33) {
                  return "RtnError: Values of Any Record Is Not Equal TO Required Values .. " + c;
               }

               if (mrRecord[0].length() == 13) {
                  mrRecord[0] = "0" + mrRecord[0];
               } else {
                  mrRecord[0] = mrRecord[0];
               }

               custMRReading.setBatchNo(mrRecord[0].substring(0, 2));
               custMRReading.setSubdivNo(mrRecord[0].substring(2, 7));
               custMRReading.setConsumerNo(mrRecord[0].substring(7, 14));
               custMRReading.setKwhStatusSet_1(Double.parseDouble(mrRecord[1]));
               custMRReading.setKwhReadingSet_1(Double.parseDouble(mrRecord[2]));
               custMRReading.setKvarhStatusSet_1(Double.parseDouble(mrRecord[3]));
               custMRReading.setKvarhReadingSet_1(Double.parseDouble(mrRecord[4]));
               custMRReading.setMDIStatusSet_1(Double.parseDouble(mrRecord[5]));
               custMRReading.setMDIReadingSet_1(Double.parseDouble(mrRecord[6]));
               custMRReading.setMDIChargedSet_1(Double.parseDouble(mrRecord[7]));
               custMRReading.setMDIResetNoSet_1(Double.parseDouble(mrRecord[8]));
               custMRReading.setKwhStatusSet_2(Double.parseDouble(mrRecord[9]));
               custMRReading.setKwhReadingSet_2(Double.parseDouble(mrRecord[10]));
               custMRReading.setKvarhStatusSet_2(Double.parseDouble(mrRecord[11]));
               custMRReading.setKvarhReadingSet_2(Double.parseDouble(mrRecord[12]));
               custMRReading.setMDIStatusSet_2(Double.parseDouble(mrRecord[13]));
               custMRReading.setMDIReadingSet_2(Double.parseDouble(mrRecord[14]));
               custMRReading.setMDIChargedSet_2(Double.parseDouble(mrRecord[15]));
               custMRReading.setMDIResetNoSet_2(Double.parseDouble(mrRecord[16]));
               custMRReading.setKwhStatusSet_3(Double.parseDouble(mrRecord[17]));
               custMRReading.setKwhReadingSet_3(Double.parseDouble(mrRecord[18]));
               custMRReading.setKvarhStatusSet_3(Double.parseDouble(mrRecord[19]));
               custMRReading.setKvarhReadingSet_3(Double.parseDouble(mrRecord[20]));
               custMRReading.setMDIStatusSet_3(Double.parseDouble(mrRecord[21]));
               custMRReading.setMDIReadingSet_3(Double.parseDouble(mrRecord[22]));
               custMRReading.setMDIChargedSet_3(Double.parseDouble(mrRecord[23]));
               custMRReading.setMDIResetNoSet_3(Double.parseDouble(mrRecord[24]));
               custMRReading.setKwhStatusSet_4(Double.parseDouble(mrRecord[25]));
               custMRReading.setKwhReadingSet_4(Double.parseDouble(mrRecord[26]));
               custMRReading.setKvarhStatusSet_4(Double.parseDouble(mrRecord[27]));
               custMRReading.setKvarhReadingSet_4(Double.parseDouble(mrRecord[28]));
               custMRReading.setMDIStatusSet_4(Double.parseDouble(mrRecord[29]));
               custMRReading.setMDIReadingSet_4(Double.parseDouble(mrRecord[30]));
               custMRReading.setMDIChargedSet_4(Double.parseDouble(mrRecord[31]));
               custMRReading.setMDIResetNoSet_4(Double.parseDouble(mrRecord[32]));
               CustomerMR.add(custMRReading);
            }
         }

         bin.close();

         for(CustomerMRData mr : CustomerMR) {
            MR_table.put(mr.getConsumerNo(), mr);
         }

         String str_query = " SELECT  \n \t\t\tCUST_B_ID_REF, \n \t\t\tOU_CODE, \n \t\t\tLPAD(CUST_CONSUMERNO,7,0) CUST_CONSUMERNO, \n \t\t\tUMRMD_ID, \n \t\t\tUMRD_ID, \n \t\t\tUMRMD_SETNO , UMRMD_metercategory , \t\t\tUMRMD_PRESENTREADING , UMRMD_MULTIPLYINGFACTOR , UMRMD_PREVIOUSREADING , UMRMD_METERRANGE \n \t\tFROM TBL_MRDETAIL  \n \t\tINNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n \t\tINNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n \t\tINNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n \t\tWHERE UMRD_DOC_ID_REF = " + document_id + " AND UMRD_VERSION = " + Current_Version + " AND ABS(CUST_STATUS) <> 2 AND \n " + "       CUST_B_ID_REF =" + batch + " and  OU_CODE = " + subd;
         if (!m_userDoc.pbl_bln_addNewTable("MR_TABLE", str_query)) {
            System.out.println("**** Error in adding new table MR Import Utility");
            m_userDoc.pbl_vid_removeTable("MR_TABLE");
            return "RtnError: MR Import Failure.";
         }

         int iterate = 0;
         if (!m_userDoc.pbl_bln_StartTransaction()) {
            return "RtnError: MR Import Failure.";
         }

         while(m_userDoc.pbl_bln_isNextRowAvailable("MR_TABLE")) {
            String consumerNo = m_userDoc.pbl_str_getData("MR_TABLE", "CUST_CONSUMERNO");
            System.out.println("Consumer no is ==== " + consumerNo);
            if (MR_table.containsKey(consumerNo)) {
               ++iterate;
               CustomerMRData mr = (CustomerMRData)MR_table.get(consumerNo);
               int meterRange = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_METERRANGE"));
               double mf = Double.parseDouble(m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_MULTIPLYINGFACTOR"));
               double previous_read = Double.parseDouble(m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_PREVIOUSREADING"));
               double unit_advance = (double)0.0F;
               if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("1") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("1") && mr.getConsumerNo().equals(consumerNo)) {
                  double present_Read = mr.getKwhReadingSet_1();
                  if (batch > 0 && batch <= 20) {
                     if (mr.getKwhStatusSet_1() != (double)0.0F && mr.getKwhStatusSet_1() != (double)4.0F && mr.getKwhStatusSet_1() != (double)6.0F && mr.getKwhStatusSet_1() != (double)8.0F) {
                        if (mr.getKwhStatusSet_1() == (double)7.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        present_Read = mr.getKwhReadingSet_1();
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (batch > 20) {
                     if (mr.getKwhStatusSet_1() != (double)0.0F && mr.getKwhStatusSet_1() != (double)4.0F && mr.getKwhStatusSet_1() != (double)8.0F) {
                        if (mr.getKwhStatusSet_1() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("1") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("2") && mr.getConsumerNo().equals(consumerNo)) {
                  double present_Read = mr.getKvarhReadingSet_1();
                  if (batch > 20) {
                     if (mr.getKvarhStatusSet_1() != (double)0.0F && mr.getKvarhStatusSet_1() != (double)4.0F && mr.getKvarhStatusSet_1() != (double)8.0F) {
                        if (mr.getKvarhStatusSet_1() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else {
                     update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("1") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("3") && mr.getConsumerNo().equals(consumerNo)) {
                  update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getMDIStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + mr.getMDIChargedSet_1() + " , \n" + " \t\tUMRMD_RESETNO  = " + mr.getMDIResetNoSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getMDIReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("2") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("1") && mr.getConsumerNo().equals(consumerNo)) {
                  double present_Read = mr.getKwhReadingSet_2();
                  if (batch > 0 && batch <= 20) {
                     if (mr.getKwhStatusSet_2() != (double)0.0F && mr.getKwhStatusSet_2() != (double)4.0F && mr.getKwhStatusSet_2() != (double)6.0F && mr.getKwhStatusSet_2() != (double)8.0F) {
                        if (mr.getKwhStatusSet_2() == (double)7.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (batch > 20) {
                     if (mr.getKwhStatusSet_2() != (double)0.0F && mr.getKwhStatusSet_2() != (double)4.0F && mr.getKwhStatusSet_2() != (double)8.0F) {
                        if (mr.getKwhStatusSet_2() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("2") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("2") && mr.getConsumerNo().equals(consumerNo)) {
                  double present_Read = mr.getKvarhReadingSet_2();
                  if (batch > 20) {
                     if (mr.getKvarhStatusSet_2() != (double)0.0F && mr.getKvarhStatusSet_2() != (double)4.0F && mr.getKvarhStatusSet_2() != (double)8.0F) {
                        if (mr.getKvarhStatusSet_2() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else {
                     update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("2") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("3") && mr.getConsumerNo().equals(consumerNo)) {
                  update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getMDIStatusSet_2() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + mr.getMDIChargedSet_2() + " , \n" + " \t\tUMRMD_RESETNO  = " + mr.getMDIResetNoSet_2() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getMDIReadingSet_2() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("3") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("1") && mr.getConsumerNo().equals(consumerNo)) {
                  double present_Read = mr.getKwhReadingSet_3();
                  if (batch > 0 && batch <= 20) {
                     if (mr.getKwhStatusSet_3() != (double)0.0F && mr.getKwhStatusSet_3() != (double)4.0F && mr.getKwhStatusSet_3() != (double)6.0F && mr.getKwhStatusSet_3() != (double)8.0F) {
                        if (mr.getKwhStatusSet_3() == (double)7.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (batch > 20) {
                     if (mr.getKwhStatusSet_3() != (double)0.0F && mr.getKwhStatusSet_3() != (double)4.0F && mr.getKwhStatusSet_3() != (double)8.0F) {
                        if (mr.getKwhStatusSet_3() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("3") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("2") && mr.getConsumerNo().equals(consumerNo)) {
                  double present_Read = mr.getKvarhReadingSet_3();
                  if (batch > 20) {
                     if (mr.getKvarhStatusSet_3() != (double)0.0F && mr.getKvarhStatusSet_3() != (double)4.0F && mr.getKvarhStatusSet_3() != (double)8.0F) {
                        if (mr.getKvarhStatusSet_3() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else {
                     update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_3() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("3") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("3") && mr.getConsumerNo().equals(consumerNo)) {
                  update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getMDIStatusSet_3() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + mr.getMDIChargedSet_3() + " , \n" + " \t\tUMRMD_RESETNO  = " + mr.getMDIResetNoSet_3() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getMDIReadingSet_3() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("4") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("1") && mr.getConsumerNo().equals(consumerNo)) {
                  double present_Read = mr.getKwhReadingSet_4();
                  if (batch > 0 && batch <= 20) {
                     System.out.print("batch no = " + batch);
                     if (mr.getKwhStatusSet_4() != (double)0.0F && mr.getKwhStatusSet_4() != (double)4.0F && mr.getKwhStatusSet_4() != (double)6.0F && mr.getKwhStatusSet_4() != (double)8.0F) {
                        if (mr.getKwhStatusSet_4() == (double)7.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else if (batch > 20) {
                     System.out.print("batch no = " + batch);
                     if (mr.getKwhStatusSet_4() != (double)0.0F && mr.getKwhStatusSet_4() != (double)4.0F && mr.getKwhStatusSet_4() != (double)8.0F) {
                        if (mr.getKwhStatusSet_4() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("4") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("2") && mr.getConsumerNo().equals(consumerNo)) {
                  double present_Read = mr.getKvarhReadingSet_4();
                  if (batch > 20) {
                     System.out.print("batch no = " + batch);
                     if (mr.getKvarhStatusSet_4() != (double)0.0F && mr.getKvarhStatusSet_4() != (double)4.0F && mr.getKvarhStatusSet_4() != (double)8.0F) {
                        if (mr.getKvarhStatusSet_4() == (double)5.0F) {
                           unit_advance = (Math.pow((double)10.0F, (double)meterRange) + present_Read - previous_read) * mf;
                           if (unit_advance > (double)0.0F) {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           } else {
                              update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                           }
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     } else {
                        unit_advance = (present_Read - previous_read) * mf;
                        if (unit_advance > (double)0.0F) {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + unit_advance + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        } else {
                           update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = 0 , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                        }
                     }
                  } else {
                     update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKvarhStatusSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKvarhReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  }

                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               } else if (m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO").equals("4") && m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_metercategory").equals("3") && mr.getConsumerNo().equals(consumerNo)) {
                  update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getMDIStatusSet_4() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + mr.getMDIChargedSet_4() + " , \n" + " \t\tUMRMD_RESETNO  = " + mr.getMDIResetNoSet_4() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getMDIReadingSet_4() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                  if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                     System.out.println("Unsuccessfull\t" + update_query);
                     m_userDoc.pbl_bln_RollbackTransaction();
                     return "RtnError: MR Import Failure.";
                  }
               }

               ++records;
            }
         }

         m_userDoc.pbl_vid_removeTable("MR_TABLE");
         if (status != 17) {
            update_query = " update tbl_doc_index set DOC_ISPOSTED = 9  where DOC_ID = " + document_id;
         } else {
            update_query = " update tbl_doc_index set DOC_ISPOSTED = 9 where DOC_ID = " + document_id;
         }

         if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
            System.out.println("Unsuccessfull\t" + update_query);
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }

         if (status != 17) {
            update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
            update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + "," + -Current_Version + ",'MR Under Process (TECHLOGIX IMPORT) RE IMPORT ',2,2)";
         } else {
            update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
            update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + ",0,'MR Under Process (TECHLOGIX IMPORT)',2,2)";
         }

         if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
            System.out.println("Unsuccessfull\t" + update_query);
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }

         System.out.println(" Total Record  = " + int_counter + "  Iteration value is " + iterate);
         update_query = "DELETE FROM MR_K_TAB2 WHERE MR_K_TAB1_ID = " + rec_id;
         if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
            System.out.println("Unsuccessfull\t" + update_query);
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }

         update_query = "INSERT INTO MR_K_TAB2 ( \n MR_K_TAB1_ID, \n ISOVERLOOKED, \n FEDER, \n TARIF, \n SANC_LOAD, \n CUSTOMER_ID, \n REF_NO, \n MF, \n METER_SEQ, \n METER_RANGE, \n PRE_METER_STATUS, \n PRE_METER_READING, \n CORRES_MONTH_UNITS, \n ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID, \n METER_STATUS, \n PRES_MR, \n UNITS_ADVANCED, \n UNITS_TOBE_BILLED, \n MR_K_TAB2_ID, \n CUST_STATUS, \n REC_ID, \n CUST_ISWAPDAEMPLOYEE, \n PRV_MONTH_UNITS, \n LOCKTIMEREAD)  \n SELECT  " + rec_id + ", \n" + " 'N' , \n" + "  LPAD(F_CODE,6,0), \n" + "  LPAD(TRF_CODE,2,0), \n" + "  CUST_LOAD, \n" + "  CUST_ID, \n" + "  (LPAD(B_NO,2,0)  ||'-'|| OU_CODE ||'-'||LPAD(CUST_CONSUMERNO,7,0)), \n" + "  UMRMD_MULTIPLYINGFACTOR, \n" + "  UMRMD_SETNO, \n" + "  UMRMD_METERRANGE AS METERRANGE, \n" + "  UMRMD_PREVOUSMETERSTATUS AS PREV_METER_STATUS, \n" + "  UMRMD_PREVIOUSREADING,  \n" + "  UMRMD_CORRESPONDINGMONTHUNITS, \n" + "  CASE WHEN UMRD_CUSTOMERSTATUS IN(-3,-2,2)  THEN 'N' ELSE 'Y' END,SYSDATE,0,SYSDATE,0,0,0, \n" + "  CASE WHEN UMRMD_METERSTATUS = 0 THEN '' ELSE TO_CHAR(UMRMD_METERSTATUS) END, \n" + "  UMRMD_PRESENTREADING, \n" + "  UMRMD_UNITSADVANCED, \n" + "  UMRMD_UNITSTOBEBILLED, \n" + "  UMRMD_ID, \n" + "  UMRD_CUSTOMERSTATUS, \n" + "  MR_K_TAB2_ID.NEXTVAL, \n" + "  CUST_ISWAPDAEMPLOYEE, \n" + "  UMRMD_PREVIOUSMONTHUNITS, \n" + "  UMRMD_LOCKTIMEREAD \n" + " FROM  TBL_MRDETAIL  \n" + " INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n" + " INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF  \n" + " INNER JOIN TBL_MD_BATCHES ON  B_ID = CUST_B_ID_REF  \n" + " INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + " INNER JOIN TBL_MRMETERDETAIL ON UMRD_ID=UMRMD_UMRD_ID_REF   \n" + " INNER JOIN TBL_MD_FEEDERS  ON  UMRMD_F_ID_REF = F_ID \n" + " WHERE UMRD_DOC_ID_REF = " + document_id + "  \n" + " \tAND UMRD_VERSION = " + Current_Version + " \n" + " \tAND NVL(UMRMD_METERSTATUS,0) IN (0,1,2,3,4,5,6,7,8,9) ";
         if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
            System.out.println("Unsuccessfull\t" + update_query);
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }
      } catch (Exception e) {
         try {
            bin.close();
         } catch (IOException e1) {
            e1.printStackTrace();
         }

         System.out.println("Exception " + e);
         return "RtnError: " + e;
      }

      if (!m_userDoc.pbl_bln_CommitTransaction()) {
         System.out.println("******** Error in commiting oracle connection ");
         m_userDoc.pbl_bln_RollbackTransaction();
         return "RtnError: MR Import Failure.";
      } else {
         m_userDoc = new pbl_cls_Document();
         if (int_doct_id == 4) {
            System.out.println("{ ? = call FNC_RECONCILE_MR (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            String str_return = m_userDoc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR(" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            if (!str_return.equals("1")) {
               System.out.println("MR not Reconcile");
               return "RtnError: Reconcilation Failure\n" + str_return;
            }
         } else {
            System.out.println("{ ? = call FNC_RECONCILE_MR_MDI (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI(" + rec_id + "," + document_id + "," + int_doct_id + ") }")) {
               System.out.println("MR not Reconcile");
               return "RtnError: Reconcilation Failure";
            }
         }

         m_userDoc = new pbl_cls_Document();
         if (!m_userDoc.pbl_bln_StartTransaction()) {
            System.out.println("Transaction not started.------>pbl_vid_generateMRPreEnter()");
            return "RtnError: Provisional Reconciliation Failure (Import MR).";
         } else if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_PRO_MR(" + document_id + "," + rec_id + ") }")) {
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: Provisional Reconciliation Failure.";
         } else {
            if (m_userDoc.pbl_bln_CommitTransaction()) {
               System.out.println("CommitTransaction");
            } else if (m_userDoc.pbl_bln_RollbackTransaction()) {
               System.out.println("RollbackTransaction");
               return "RtnError: Provisional Reconciliation Failure.";
            }

            System.out.println("Again Reconcilation ........... ");
            m_userDoc = new pbl_cls_Document();
            if (int_doct_id == 4) {
               System.out.println("2nd time in IF  condition ........... ");
               System.out.println("{ ? = call FNC_RECONCILE_MR (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
               String str_return = m_userDoc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR(" + rec_id + "," + document_id + "," + int_doct_id + ") }");
               if (!str_return.equals("1")) {
                  System.out.println("MR not Reconcile");
                  return "RtnError: Reconcilation Failure\n" + str_return;
               }
            } else {
               System.out.println("2nd time in else  condition ........... ");
               System.out.println("{ ? = call FNC_RECONCILE_MR_MDI (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
               if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI(" + rec_id + "," + document_id + "," + int_doct_id + ") }")) {
                  System.out.println("MR not Reconcile");
                  return "RtnError: Reconcilation Failure";
               }
            }

            return " MR Records SuccessFully Imported .... " + records;
         }
      }
   }

   public String copyData_ofPITC(String Source, int document_id, int rec_id, pbl_cls_Document m_userDoc, int batch, int subd, int m_int_UserID, int m_int_OU_ID, int int_doct_id, int Current_Version, int status) {
      System.out.println(" copyData_ofPITC Function stated here ...................    ");
      int int_mrbillcyc_id = 0;
      String str_mrbill_id = " SELECT DOC_BILLCYC_ID_REF fROM TBL_DOC_INDEX WHERE DOC_ID = " + document_id + " ";
      m_userDoc.prt_vid_setQuery(str_mrbill_id);

      try {
         int_mrbillcyc_id = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
      } catch (Exception var152) {
      }

      int records = 0;
      double dou_presentreading_set1 = (double)0.0F;
      double dou_presentreading_set2 = (double)0.0F;
      double dou_isapnareading1 = (double)0.0F;
      double dou_isapnareading2 = (double)0.0F;
      String isApnaReading = "N";
      String str_premiss_ref1 = "";
      String str_premiss_ref2 = "";
      String str_premiss_ref3 = "";
      String str_premiss_ref4 = "";
      String str_premiss_ref5 = "";
      String str_rejectinReasons = "";
      String str_owner_name = "";
      String str_owner_cnic_qr = "";
      String str_owner_cnic_entry = "";
      String str_owner_mobile_no = "";
      String str_owner_address = "";
      String str_occupant_address = "";
      String str_occupant_status = "";
      String str_occupant_name = "";
      String str_occupant_cnic_qr = "";
      String str_occupant_cnic_entry = "";
      String str_occupant_mobile_no = "";
      int int_days = 0;
      if (int_doct_id == 4) {
         int int_length = 0;
         System.out.println("importing for general batches started here TYPE 4 ............    ");
         System.out.println("importing for general batches started here  YPE 4............    ");
         System.out.println("importing for general batches started here  YPE 4............    ");
         String update_query = "";
         String insertQuery = "";
         String delete_query = "";
         new Hashtable();
         int int_counter = 0;
         BufferedReader bin = null;

         try {
            new FileInputStream(Source);
            FileReader freader = new FileReader(new File(Source));
            bin = new BufferedReader(freader);
            ArrayList<CustomerMRData> CustomerMR = new ArrayList();

            String b;
            CustomerMRData custMRReading;
            for(int count = 0; (b = bin.readLine()) != null; CustomerMR.add(custMRReading)) {
               int_length = b.length();
               ++count;
               ++int_counter;
               custMRReading = new CustomerMRData();
               if (int_length != 740) {
                  return "RtnError: MR Import Failure (Record Length Not Valid. Record No = " + count + ").";
               }

               String[] mrRecord = null;
               mrRecord = new String[]{b.substring(0, 5), b.substring(5, 7), b.substring(7, 8), b.substring(8, 13), b.substring(13, 20), b.substring(20, 29), b.substring(29, 38), b.substring(38, 47), b.substring(47, 56), b.substring(56, 57), b.substring(57, 58), b.substring(58, 59), b.substring(59, 60), b.substring(60, 61), b.substring(62, 67), b.substring(161, 170), b.substring(170, 179), b.substring(179, 190), b.substring(87, 96), b.substring(96, 105), b.substring(105, 135), b.substring(135, 143), b.substring(288, 289), b.substring(190, 203), b.substring(75, 87), b.substring(294, 303), b.substring(303, 304), b.substring(208, 222), b.substring(222, 236), b.substring(236, 250), b.substring(250, 264), b.substring(264, 278), b.substring(304, 334), b.substring(334, 394), b.substring(394, 407), b.substring(407, 420), b.substring(420, 432), b.substring(432, 532), b.substring(532, 542), b.substring(542, 602), b.substring(602, 615), b.substring(615, 628), b.substring(628, 640), b.substring(640, 740)};
               double presentReading = Double.parseDouble(mrRecord[15]);
               custMRReading.setRef(mrRecord[0]);
               custMRReading.setBatchNo(mrRecord[1]);
               custMRReading.setSubdivNo(mrRecord[3]);
               custMRReading.setConsumerNo(mrRecord[4]);
               custMRReading.PresRead = Double.parseDouble(mrRecord[15]);
               custMRReading.CommuRead = Double.parseDouble(mrRecord[16]);
               custMRReading.MF = Double.parseDouble(mrRecord[17]);
               custMRReading.set_Latitude(mrRecord[18]);
               custMRReading.set_Longitude(mrRecord[19]);
               custMRReading.set_readerName(mrRecord[20]);
               custMRReading.set_SnapDate(mrRecord[21]);
               custMRReading.setStr_meterstatic_nonstatic(mrRecord[22]);
               custMRReading.setCNICNumber(mrRecord[23]);
               custMRReading.setContactNumber(mrRecord[24]);

               try {
                  custMRReading.setKwhStatusSet_1(Double.parseDouble(mrRecord[13]));
               } catch (Exception var151) {
                  custMRReading.setKwhStatusSet_1((double)0.0F);
               }

               custMRReading.setSetno(Integer.parseInt(mrRecord[11]));
               custMRReading.setKwhReadingSet_1(Double.parseDouble(mrRecord[6]));
               custMRReading.setDou_isapnareading1(Double.parseDouble(mrRecord[25]));
               custMRReading.setIsApnaReading(mrRecord[26]);
               custMRReading.setPREMISES_ref_no1(mrRecord[27]);
               custMRReading.setPREMISES_ref_no2(mrRecord[28]);
               custMRReading.setPREMISES_ref_no3(mrRecord[29]);
               custMRReading.setPREMISES_ref_no4(mrRecord[30]);
               custMRReading.setPREMISES_ref_no5(mrRecord[31]);
               custMRReading.setRejectionReasons(mrRecord[32]);
               custMRReading.setOwner_name(mrRecord[33]);
               custMRReading.setOwner_cnic_qr(mrRecord[34]);
               custMRReading.setOwner_cnic_entry(mrRecord[35]);
               custMRReading.setOwner_mobile_no(mrRecord[36]);
               custMRReading.setOwner_address(mrRecord[37]);
               custMRReading.setOccupant_status(mrRecord[38]);
               custMRReading.setOccupant_name(mrRecord[39]);
               custMRReading.setOccupant_cnic_qr(mrRecord[40]);
               custMRReading.setOccupant_cnic_entry(mrRecord[41]);
               custMRReading.setOccupant_mobile_no(mrRecord[42]);
               Double dbl = (double)0.0F;

               try {
                  dbl = Double.parseDouble(mrRecord[5]);
               } catch (Exception var150) {
                  dbl = (double)0.0F;
               }

               custMRReading.setUnitsAdvancedSet_1(dbl);
               custMRReading.setTGM_Mdi_Prs_ReadingGedSet_1(Double.parseDouble(mrRecord[15]));
               custMRReading.setTGM_Mdi_Cumm_ReadingSet_1(Double.parseDouble(mrRecord[16]));
               custMRReading.setTGM_Mdi_MfSet_1(Double.parseDouble(mrRecord[17]));
               if (custMRReading.PresRead != (double)0.0F) {
                  System.out.println("__________________________________123");
                  System.out.println(custMRReading.PresRead);
                  System.out.println(custMRReading.CommuRead);
                  System.out.println(custMRReading.MF);
               }
            }

            bin.close();
            String str_query = " SELECT  \n \t\t\tCUST_B_ID_REF, \n \t\t\tOU_CODE, \n \t\t\tLPAD(CUST_CONSUMERNO,7,0) CUST_CONSUMERNO, \n \t\t\tUMRMD_ID, \n \t\t\tUMRD_ID, \n \t\t\tUMRMD_SETNO , UMRMD_metercategory , \t\t\tUMRMD_PRESENTREADING , UMRMD_MULTIPLYINGFACTOR , UMRMD_PREVIOUSREADING , UMRMD_METERRANGE ,\n \t\t\tUMRD_DOC_ID_REF, UMRD_CUST_ID_REF  \n \t\tFROM TBL_MRDETAIL  \n \t\tINNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n \t\tINNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n \t\tINNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n \t\tWHERE UMRD_DOC_ID_REF = " + document_id + " AND UMRD_VERSION = " + Current_Version + " " + "AND UMRMD_metercategory = 1 AND ABS(CUST_STATUS) <> 2" + " AND NVL(CUST_ISAMR,0)  NOT IN ( 1,2)  AND \n " + "       CUST_B_ID_REF =" + batch + "  and  OU_CODE = " + subd;
            if (!m_userDoc.pbl_bln_addNewTable("MR_TABLE", str_query)) {
               System.out.println("**** Error in adding new table MR Import Utility");
               m_userDoc.pbl_vid_removeTable("MR_TABLE");
               return "RtnError: MR Import Failure.";
            }

            int iterate = 0;
            if (!m_userDoc.pbl_bln_StartTransaction()) {
               return "RtnError: MR Import Failure.";
            }

            int Prev_version;
            while(true) {
               if (!m_userDoc.pbl_bln_isNextRowAvailable("MR_TABLE")) {
                  m_userDoc.pbl_vid_removeTable("MR_TABLE");
                  Prev_version = Current_Version;
                  Current_Version = Current_Version;
                  if (status != 17) {
                     update_query = " update tbl_doc_index set DOC_ISPOSTED = 9  where DOC_ID = " + document_id;
                  } else {
                     update_query = " update tbl_doc_index set DOC_ISPOSTED = 9 where DOC_ID = " + document_id;
                  }
                  break;
               }

               String consumerNo = m_userDoc.pbl_str_getData("MR_TABLE", "CUST_CONSUMERNO");
               int setno = 1;

               try {
                  setno = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE", "UMRMD_SETNO"));
               } catch (Exception var149) {
                  setno = 1;
               }

               int int_cust_id_Ref = 0;

               try {
                  int_cust_id_Ref = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE", "UMRD_CUST_ID_REF"));
               } catch (Exception var148) {
                  setno = 1;
               }

               for(CustomerMRData mr : CustomerMR) {
                  if (mr.getConsumerNo().equalsIgnoreCase(consumerNo) && mr.getSetno() == setno) {
                     if (mr.PresRead != (double)0.0F || mr.CommuRead != (double)0.0F || mr.MF != (double)0.0F) {
                        delete_query = "DELETE FROM TBL_GENERAL_MDI WHERE tgm_doc_id_ref = " + document_id + " and  TGM_CUST_ID_REF = " + int_cust_id_Ref + " and TGM_SETNO = " + setno + " ";
                        if (!m_userDoc.pbl_bln_AddToTransaction(delete_query)) {
                           System.out.println("Unsuccessfull \t" + delete_query);
                           m_userDoc.pbl_bln_RollbackTransaction();
                           return "RtnError: MR Import Failure.";
                        }

                        insertQuery = "insert into LESCOPROD.TBL_GENERAL_MDI ( \n \tTGM_DOC_ID_REF, \n \tTGM_CUST_ID_REF, \n \tTGM_SETNO, \n \tTGM_MDI_PRS_READING, \n \tTGM_MDI_CUMM_READING, \n \tTGM_MDI_MF \n \t) values (  " + document_id + " , " + int_cust_id_Ref + " , " + setno + "," + " " + mr.PresRead + " , " + mr.CommuRead + ", " + mr.MF + " )\n";
                        if (!m_userDoc.pbl_bln_AddToTransaction(insertQuery)) {
                           System.out.println("Unsuccessfull \t" + insertQuery);
                           m_userDoc.pbl_bln_RollbackTransaction();
                           return "RtnError: MR Import Failure..";
                        }
                     }

                     String update_rea = "";
                     if (setno == 1) {
                        String snapdate = mr.snapDate;
                        String str_cellno = "";
                        String str_cnic = "";
                        String staticNonStatic = mr.str_meterstatic_nonstatic;
                        str_cellno = mr.getContactNumber();
                        str_cnic = mr.getCNICNumber();

                        try {
                           str_owner_name = mr.getOwner_name();
                        } catch (NullPointerException var147) {
                           str_owner_name = null;
                        }

                        if (str_owner_name != null && (str_owner_name.equals("                                                            ") || str_owner_name.equals("000000000000000000000000000000000000000000000000000000000000") || str_owner_name.trim().equals("0"))) {
                           str_owner_name = null;
                        }

                        try {
                           str_owner_cnic_qr = mr.getOwner_cnic_qr();
                        } catch (NullPointerException var146) {
                           str_owner_cnic_qr = null;
                        }

                        if (str_owner_cnic_qr != null && (str_owner_cnic_qr.equals("             ") || str_owner_cnic_qr.equals("0000000000000") || str_owner_cnic_qr.trim().equals("0"))) {
                           str_owner_cnic_qr = null;
                        }

                        try {
                           str_owner_cnic_entry = mr.getOwner_cnic_entry();
                        } catch (NullPointerException var145) {
                           str_owner_cnic_entry = null;
                        }

                        if (str_owner_cnic_entry != null && (str_owner_cnic_entry.equals("             ") || str_owner_cnic_entry.equals("0000000000000") || str_owner_cnic_entry.trim().equals("0"))) {
                           str_owner_cnic_entry = null;
                        }

                        try {
                           str_owner_mobile_no = mr.getOwner_mobile_no();
                        } catch (NullPointerException var144) {
                           str_owner_mobile_no = null;
                        }

                        if (str_owner_mobile_no != null && (str_owner_mobile_no.equals("            ") || str_owner_mobile_no.equals("000000000000") || str_owner_mobile_no.trim().equals("0"))) {
                           str_owner_mobile_no = null;
                        }

                        System.out.println("*************  3 testing ");

                        try {
                           str_owner_address = mr.getOwner_address();
                        } catch (NullPointerException var143) {
                           str_owner_address = null;
                        }

                        if (str_owner_address != null && (str_owner_address.equals("                                                                                                    ") || str_owner_address.equals("0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000") || str_owner_address.trim().equals("0"))) {
                           str_owner_address = null;
                        }

                        try {
                           str_occupant_status = mr.getOccupant_status();
                        } catch (NullPointerException var142) {
                           str_occupant_status = null;
                        }

                        if (str_occupant_status != null && (str_occupant_status.equals("          ") || str_occupant_status.equals("0000000000") || str_occupant_status.trim().equals("0"))) {
                           str_occupant_status = null;
                        }

                        try {
                           str_occupant_name = mr.getOccupant_name();
                        } catch (NullPointerException var141) {
                           str_occupant_name = null;
                        }

                        if (str_occupant_name != null && (str_occupant_name.equals("                                                            ") || str_occupant_name.equals("000000000000000000000000000000000000000000000000000000000000") || str_occupant_name.trim().equals("0"))) {
                           str_occupant_name = null;
                        }

                        try {
                           str_occupant_cnic_qr = mr.getOccupant_cnic_qr();
                        } catch (NullPointerException var140) {
                           str_occupant_cnic_qr = null;
                        }

                        if (str_occupant_cnic_qr != null && (str_occupant_cnic_qr.equals("             ") || str_occupant_cnic_qr.equals("0000000000000") || str_occupant_cnic_qr.trim().equals("0"))) {
                           str_occupant_cnic_qr = null;
                        }

                        try {
                           str_occupant_cnic_entry = mr.getOccupant_cnic_entry();
                        } catch (NullPointerException var139) {
                           str_occupant_cnic_entry = null;
                        }

                        if (str_occupant_cnic_entry != null && (str_occupant_cnic_entry.equals("             ") || str_occupant_cnic_entry.equals("0000000000000") || str_occupant_cnic_entry.trim().equals("0"))) {
                           str_occupant_cnic_entry = null;
                        }

                        try {
                           str_occupant_mobile_no = mr.getOccupant_mobile_no();
                        } catch (NullPointerException var138) {
                           str_occupant_mobile_no = null;
                        }

                        if (str_occupant_mobile_no != null && (str_occupant_mobile_no.equals("            ") || str_occupant_mobile_no.equals("000000000000") || str_occupant_mobile_no.trim().equals("0"))) {
                           str_occupant_mobile_no = null;
                        }

                        try {
                           str_rejectinReasons = mr.getRejectionReasons();
                        } catch (NullPointerException var137) {
                           str_rejectinReasons = null;
                        }

                        if (str_rejectinReasons != null && (str_rejectinReasons.equals("                              ") || str_rejectinReasons.equals("000000000000000000000000000000") || str_rejectinReasons.trim().equals("0"))) {
                           String var182 = null;
                        }

                        try {
                           str_rejectinReasons = mr.getRejectionReasons();
                        } catch (NullPointerException var136) {
                           str_rejectinReasons = null;
                        }

                        if (snapdate.equals("        ") || snapdate.equals("00000000")) {
                           snapdate = null;
                        }

                        if (str_cellno.equals("            ") || str_cellno.trim().equals("0") || !str_cellno.startsWith("923")) {
                           str_cellno = null;
                        }

                        if (staticNonStatic.equals(" ")) {
                           staticNonStatic = null;
                        }

                        dou_presentreading_set1 = (double)0.0F;
                        dou_presentreading_set2 = (double)0.0F;
                        dou_isapnareading1 = (double)0.0F;
                        dou_isapnareading2 = (double)0.0F;
                        isApnaReading = "N";
                        str_premiss_ref1 = "00000000000000";
                        str_premiss_ref2 = "00000000000000";
                        str_premiss_ref3 = "00000000000000";
                        str_premiss_ref4 = "00000000000000";
                        str_premiss_ref5 = "00000000000000";

                        try {
                           str_premiss_ref1 = mr.getPREMISES_ref_no1();
                        } catch (NullPointerException var135) {
                           str_premiss_ref1 = "00000000000000";
                        }

                        try {
                           str_premiss_ref2 = mr.getPREMISES_ref_no2();
                        } catch (NullPointerException var134) {
                           str_premiss_ref2 = "00000000000000";
                        }

                        try {
                           str_premiss_ref3 = mr.getPREMISES_ref_no3();
                        } catch (NullPointerException var133) {
                           str_premiss_ref3 = "00000000000000";
                        }

                        try {
                           str_premiss_ref4 = mr.getPREMISES_ref_no4();
                        } catch (NullPointerException var132) {
                           str_premiss_ref4 = "00000000000000";
                        }

                        try {
                           str_premiss_ref5 = mr.getPREMISES_ref_no5();
                        } catch (NullPointerException var131) {
                           str_premiss_ref5 = "00000000000000";
                        }

                        try {
                           dou_presentreading_set1 = mr.getKwhReadingSet_1();
                        } catch (NullPointerException var130) {
                           dou_presentreading_set1 = (double)0.0F;
                        }

                        if (str_premiss_ref1.equals("00000000000000")) {
                           str_premiss_ref1 = null;
                        }

                        if (str_premiss_ref2.equals("00000000000000")) {
                           str_premiss_ref2 = null;
                        }

                        if (str_premiss_ref3.equals("00000000000000")) {
                           str_premiss_ref3 = null;
                        }

                        if (str_premiss_ref4.equals("00000000000000")) {
                           str_premiss_ref4 = null;
                        }

                        if (str_premiss_ref5.equals("00000000000000")) {
                           str_premiss_ref5 = null;
                        }

                        try {
                           dou_isapnareading1 = mr.getDou_isapnareading1();
                        } catch (NullPointerException var129) {
                           dou_isapnareading1 = (double)0.0F;
                        }

                        try {
                           isApnaReading = mr.getIsApnaReading();
                        } catch (NullPointerException var128) {
                           isApnaReading = "N";
                        }

                        String Str_sDAte = "SELECT NVL(DAYSBETWEEN( SYSDATE, TO_DATE(lpad(" + snapdate + ",8,0),'DDMMYYYY')),0)  FROM DUAL";
                        m_userDoc.prt_vid_setQuery(Str_sDAte);

                        try {
                           int_days = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
                        } catch (Exception var127) {
                        }

                        if (int_days < 0 || int_days > 15) {
                           String SMdiAdvReadi2 = null;
                           return "RtnError: MR Import Failure (invalid snap date against customer id ( " + int_cust_id_Ref + " )).";
                        }

                        String deleteQ = " DELETE FROM TBL_MRLATITUDE_LONGITUDE WHERE   UMRLL_CUST_ID_REF = " + int_cust_id_Ref + "  AND UMRLL_BILLCYC_ID_rEF = " + int_mrbillcyc_id + " ";
                        if (!m_userDoc.pbl_bln_AddToTransaction(deleteQ)) {
                           System.out.println("Unsuccessfull \t" + deleteQ);
                           m_userDoc.pbl_bln_RollbackTransaction();
                           return "RtnError: MR Import Failure....";
                        }

                        String insertint = "";
                        if (int_length == 740) {
                           insertint = " INSERT INTO TBL_MRLATITUDE_LONGITUDE (  \n  UMRLL_CUST_ID_REF,  \n  UMRLL_BILLCYC_ID_REF,  \n  UMRLL_LATITUDE,  \n   UMRLL_LONGITUDE , UMRLL_DOC_ID_REF, UMRLL_SNAP_DATE, UMRLL_METERREADER ,  UMRLL_METER_STATICNONSTATIC , UMRLL_PRESENTREADING_SET1 , UMRLL_PRESENTREADING_SET2 , UMRLL_PRORATE_SNAP_DATE , UMRLL_CNIC , UMRLL_CELL_NO , UMRLL_APNI_READING_SET1 ,  UMRLL_APNI_READING_SET2 , UMRLL_IS_APNI_READING , \n  UMRLL_PREMISSES_REF1 , UMRLL_PREMISSES_REF2 , UMRLL_PREMISSES_REF3 , UMRLL_PREMISSES_REF4 , UMRLL_PREMISSES_REF5 , UMRLL_REJ_REASONS , UMRLL_OWNER_NAME , UMRLL_OWNER_CNIC_QR , UMRLL_OWNER_CNIC_ENTRY , UMRLL_OWNER_MOBILE_NO , UMRLL_OWNER_ADDRESS , UMRLL_OCCUPANT_STATUS , UMRLL_OCCUPANT_NAME , UMRLL_OCCUPANT_CNIC_QR , UMRLL_OCCUPANT_CNIC_ENTRY , UMRLL_OCCUPANT_MOBILE_NO \n   ) \n VALUES ( " + int_cust_id_Ref + " ," + " " + int_mrbillcyc_id + " , " + "  '" + mr.Latitude + "' , '" + mr.Longitude + "' ," + document_id + " , lpad(" + snapdate + ",8,0) ," + "'" + mr.readerName + "'," + staticNonStatic + " , " + dou_presentreading_set1 + "  , " + " " + dou_presentreading_set2 + " ,  " + " TO_DATE(LPAD(" + snapdate + ",8,0),'DD/MM/YYYY') ," + (str_cnic == null ? "NULL" : "'" + str_cnic.trim() + "'") + " ," + (str_cellno == null ? "NULL" : "'" + str_cellno.trim() + "'") + " ," + " " + dou_isapnareading1 + " , " + dou_isapnareading2 + " , '" + isApnaReading + "'  \n ," + " " + str_premiss_ref1 + " , " + str_premiss_ref2 + " , " + str_premiss_ref3 + " , " + str_premiss_ref4 + " , " + str_premiss_ref5 + " ," + (str_rejectinReasons == null ? "NULL" : "'" + str_rejectinReasons.trim() + "'") + " ," + (str_owner_name == null ? "NULL" : "'" + str_owner_name.trim() + "'") + " ," + (str_owner_cnic_qr == null ? "NULL" : str_owner_cnic_qr.trim()) + " ," + (str_owner_cnic_entry == null ? "NULL" : str_owner_cnic_entry.trim()) + " ," + (str_owner_mobile_no == null ? "NULL" : "'" + str_owner_mobile_no.trim() + "'") + " ," + (str_owner_address == null ? "NULL" : "'" + str_owner_address.trim() + "'") + " ," + (str_occupant_status == null ? "NULL" : "'" + str_occupant_status.trim() + "'") + " ," + (str_occupant_name == null ? "NULL" : "'" + str_occupant_name.trim() + "'") + " ," + (str_occupant_cnic_qr == null ? "NULL" : "'" + str_occupant_cnic_qr.trim() + "'") + " ," + (str_occupant_cnic_entry == null ? "NULL" : "'" + str_occupant_cnic_entry.trim() + "'") + " ," + (str_occupant_mobile_no == null ? "NULL" : "'" + str_occupant_mobile_no.trim() + "'") + " ) ";
                        }

                        if (!m_userDoc.pbl_bln_AddToTransaction(insertint)) {
                           m_userDoc.pbl_bln_RollbackTransaction();
                           return "RtnError: MR Import Failure.";
                        }
                     }

                     dou_presentreading_set2 = (double)0.0F;
                     if (setno == 2 && mr.getSetno() == 2 && setno == mr.getSetno() && mr.getConsumerNo().equalsIgnoreCase(consumerNo)) {
                        dou_presentreading_set2 = (double)0.0F;
                        dou_isapnareading2 = (double)0.0F;

                        try {
                           dou_presentreading_set2 = mr.getKwhReadingSet_1();
                        } catch (NullPointerException var126) {
                           dou_presentreading_set2 = (double)0.0F;
                        }

                        try {
                           dou_isapnareading2 = mr.getDou_isapnareading1();
                        } catch (NullPointerException var125) {
                           dou_isapnareading2 = (double)0.0F;
                        }

                        update_rea = " update TBL_MRLATITUDE_LONGITUDE   set UMRLL_PRESENTREADING_SET2 = " + dou_presentreading_set2 + " " + "  , UMRLL_APNI_READING_SET2 = " + dou_isapnareading2 + " " + " where UMRLL_CUST_ID_REF =  " + int_cust_id_Ref + "  " + " and UMRLL_DOC_ID_REF = " + document_id + "   ";
                        if (!m_userDoc.pbl_bln_AddToTransaction(update_rea)) {
                           m_userDoc.pbl_bln_RollbackTransaction();
                           return "RtnError: MR Import Failure..";
                        }
                     }

                     update_query = "UPDATE TBL_MRMETERDETAIL \n \tSET UMRMD_METERSTATUS    = " + mr.getKwhStatusSet_1() + " , \n" + " \t\tUMRMD_UNITSADVANCED  = " + mr.getUnitsAdvancedSet_1() + " , \n" + " \t\tUMRMD_PRESENTREADING = " + mr.getKwhReadingSet_1() + " \n" + " WHERE UMRMD_ID = " + m_userDoc.pbl_str_getData_str("MR_TABLE", "UMRMD_ID");
                     if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                        System.out.println("Unsuccessfull\t" + update_query);
                        m_userDoc.pbl_bln_RollbackTransaction();
                        return "RtnError: MR Import Failure.";
                     }
                     break;
                  }
               }

               ++records;
            }

            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: MR Import Failure.";
            }

            if (status != 17) {
               update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
               update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + "," + -Current_Version + ",'MR Under Process (PITC IMPORT) RE IMPORT ',2,2)";
            } else {
               update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
               update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + ",0,'MR Under Process (PITC IMPORT)',2,2)";
            }

            try {
               if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                  System.out.println("Unsuccessfull\t" + update_query);
                  m_userDoc.pbl_bln_RollbackTransaction();
                  return "RtnError: MR Import Failure.";
               }
            } catch (Exception var124) {
               System.out.println("***** HISTORY NOT UPDATED ()");
            }

            System.out.println(" Total Record  = " + int_counter + "  Iteration value is " + iterate);
            update_query = "DELETE FROM MR_K_TAB2 WHERE MR_K_TAB1_ID = " + rec_id;
            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: MR Import Failure.";
            }

            update_query = "INSERT INTO MR_K_TAB2 ( \n MR_K_TAB1_ID, \n ISOVERLOOKED, \n FEDER, \n TARIF, \n SANC_LOAD, \n CUSTOMER_ID, \n REF_NO, \n MF, \n METER_SEQ, \n METER_RANGE, \n PRE_METER_STATUS, \n PRE_METER_READING, \n CORRES_MONTH_UNITS, \n ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID, \n METER_STATUS, \n PRES_MR, \n UNITS_ADVANCED, \n UNITS_TOBE_BILLED, \n MR_K_TAB2_ID, \n CUST_STATUS, \n REC_ID, \n CUST_ISWAPDAEMPLOYEE, \n PRV_MONTH_UNITS, \n LOCKTIMEREAD)  \n SELECT  " + rec_id + ", \n" + " 'N' , \n" + "  LPAD(F_CODE,6,0), \n" + "  LPAD(TRF_CODE,2,0), \n" + "  CUST_LOAD, \n" + "  CUST_ID, \n" + "  (LPAD(B_NO,2,0)  ||'-'|| OU_CODE ||'-'||LPAD(CUST_CONSUMERNO,7,0)), \n" + "  UMRMD_MULTIPLYINGFACTOR, \n" + "  UMRMD_SETNO, \n" + "  UMRMD_METERRANGE AS METERRANGE, \n" + "  UMRMD_PREVOUSMETERSTATUS AS PREV_METER_STATUS, \n" + "  UMRMD_PREVIOUSREADING,  \n" + "  UMRMD_CORRESPONDINGMONTHUNITS, \n" + "  CASE WHEN UMRD_CUSTOMERSTATUS IN(-3,-2,2)  THEN 'N' ELSE 'Y' END,SYSDATE,0,SYSDATE,0,0,0, \n" + "  CASE WHEN UMRMD_METERSTATUS = 0 THEN '' ELSE TO_CHAR(UMRMD_METERSTATUS) END, \n" + "  UMRMD_PRESENTREADING, \n" + "  UMRMD_UNITSADVANCED, \n" + "  UMRMD_UNITSTOBEBILLED, \n" + "  UMRMD_ID, \n" + "  UMRD_CUSTOMERSTATUS, \n" + "  MR_K_TAB2_ID.NEXTVAL, \n" + "  CUST_ISWAPDAEMPLOYEE, \n" + "  UMRMD_PREVIOUSMONTHUNITS, \n" + "  UMRMD_LOCKTIMEREAD \n" + " FROM  TBL_MRDETAIL  \n" + " INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n" + " INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF  \n" + " INNER JOIN TBL_MD_BATCHES ON  B_ID = CUST_B_ID_REF  \n" + " INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n" + " INNER JOIN TBL_MRMETERDETAIL ON UMRD_ID=UMRMD_UMRD_ID_REF   \n" + " INNER JOIN TBL_MD_FEEDERS  ON  UMRMD_F_ID_REF = F_ID \n" + " WHERE UMRD_DOC_ID_REF = " + document_id + "  \n" + " \tAND UMRD_VERSION = " + Prev_version + " \n" + " \tAND NVL(UMRMD_METERSTATUS,0) IN (0,1,2,3,4,5,6,7,8,9) ";
            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: MR Import Failure.";
            }
         } catch (Exception e) {
            try {
               bin.close();
            } catch (IOException e1) {
               e1.printStackTrace();
            }

            System.out.println("Exception " + e);
            return "RtnError: " + e;
         }

         if (!m_userDoc.pbl_bln_CommitTransaction()) {
            System.out.println("******** Error in commiting oracle connection ");
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }
      }

      if (int_doct_id == 5 || int_doct_id == 6) {
         System.out.println("Work for Importing MDI batches is started here ................. ");
         System.out.println("Work for Importing MDI batches is started here ................. ");
         System.out.println("Work for Importing MDI batches is started here ................. ");
         String update_query = "";
         new Hashtable();
         int int_counter = 0;
         int int_length = 0;
         BufferedReader bin = null;

         try {
            new FileInputStream(Source);
            FileReader freader = new FileReader(new File(Source));
            bin = new BufferedReader(freader);
            ArrayList<CustomerMRData_MDI> CustomerMR_MDI = new ArrayList();
            int count = 0;
            System.out.println("inserting in table here ..................   ");
            String del_query = " delete from tbl_MDI_MR_PITCIMPORT where RECORD_ID_rEF =  " + rec_id;
            m_userDoc.prt_vid_setQuery(del_query);
            if (!m_userDoc.pbl_bln_executeQuery()) {
               return " Import failure  ";
            }

            String b;
            while((b = bin.readLine()) != null) {
               ++count;
               ++int_counter;
               CustomerMRData_MDI custMRReading_MDI = new CustomerMRData_MDI();
               System.out.println("length of line is **********************1    " + b.length());
               int_length = b.length();
               System.out.println("length of line is **********************2    " + int_length);
               if (b.length() != 1550 && b.length() != 1554) {
                  return "RtnError: MR Import Failure (Record Length Not Valid. Record No = " + count + ").";
               }

               if (int_length == 1550) {
                  String mr_refno = " ";
                  String[] mrRecord = new String[7];
                  mrRecord[0] = b.substring(0, 1);
                  mrRecord[1] = b.substring(1, 9);
                  mrRecord[2] = b.substring(9, 23);
                  mrRecord[3] = b.substring(23, 24);
                  mrRecord[4] = b.substring(24, 32);
                  mrRecord[5] = b.substring(32, 33);
                  mrRecord[6] = b.substring(33, 35);
                  System.out.println(" setting value down ............. 1  ");
                  System.out.println(" setting value down ............. 2  ");
                  System.out.println(" setting value down D............. 3  ");
                  custMRReading_MDI.setMr_rec_status(b.substring(0, 1));
                  custMRReading_MDI.setMr_recno(b.substring(1, 10));
                  custMRReading_MDI.setMr_refno(b.substring(10, 24));
                  custMRReading_MDI.setMr_consumerNo(b.substring(17, 24));
                  custMRReading_MDI.setMr_total_kwh_meters(b.substring(24, 25));
                  custMRReading_MDI.setMr_san_load(b.substring(25, 33));
                  custMRReading_MDI.setMr_cons_class_cd(b.substring(33, 34));
                  custMRReading_MDI.setMr_tariff(b.substring(34, 36));
                  custMRReading_MDI.setMr_feeder_cd_1(b.substring(36, 42));
                  custMRReading_MDI.setMr_mdi_meter_status_1(b.substring(42, 43));
                  custMRReading_MDI.setMr_mdi_meter_cd_1(b.substring(43, 49));
                  custMRReading_MDI.setMr_mdi_multfact_1(b.substring(49, 60));
                  Double DMdiAdvReadi1 = (double)0.0F;
                  String SMdiAdvReadi1 = b.substring(60, 70);

                  try {
                     DMdiAdvReadi1 = Double.parseDouble(SMdiAdvReadi1);
                  } catch (Exception var123) {
                     SMdiAdvReadi1 = "0000000000";
                  }

                  custMRReading_MDI.setMr_mdi_prs_read_1(SMdiAdvReadi1);
                  custMRReading_MDI.setMr_mdi_prs_cum_read_1(b.substring(70, 81));
                  custMRReading_MDI.setMr_mdi_prv_cum_read_1(b.substring(81, 92));
                  custMRReading_MDI.setMr_mdi_meter_range_1(b.substring(92, 94));
                  custMRReading_MDI.setMr_mdi_reset_no_1(b.substring(94, 97));
                  custMRReading_MDI.setMr_kwh_meter_status_1(b.substring(97, 98));
                  custMRReading_MDI.setMr_kwh_meter_cd_1(b.substring(98, 104));
                  custMRReading_MDI.setMr_kwh_multfact_1(b.substring(104, 114));
                  custMRReading_MDI.setMr_kwh_prs_read_1(b.substring(114, 126));
                  custMRReading_MDI.setMr_kwh_prv_read_1(b.substring(126, 138));
                  custMRReading_MDI.setMr_kwh_meter_range_1(b.substring(138, 140));
                  Double DKwhAdvReadi1 = (double)0.0F;
                  String SKwhAdvReadi1 = b.substring(140, 149);

                  try {
                     DKwhAdvReadi1 = Double.parseDouble(SKwhAdvReadi1);
                  } catch (Exception var122) {
                     SKwhAdvReadi1 = "000000000";
                  }

                  custMRReading_MDI.setMr_kwh_adv_units_1(SKwhAdvReadi1);
                  custMRReading_MDI.setMr_kvarh_meter_status_1(b.substring(149, 150));
                  custMRReading_MDI.setMr_kvarh_meter_cd_1(b.substring(150, 156));
                  custMRReading_MDI.setMr_kvarh_multfact_1(b.substring(156, 166));
                  custMRReading_MDI.setMr_kvarh_prs_read_1(b.substring(166, 178));
                  custMRReading_MDI.setMr_kvarh_prv_read_1(b.substring(178, 190));
                  custMRReading_MDI.setMr_kvarh_meter_range_1(b.substring(190, 192));
                  Double DKvarhAdvReadi1 = (double)0.0F;
                  String SKvarhAdvReadi1 = b.substring(192, 201);

                  try {
                     DKvarhAdvReadi1 = Double.parseDouble(SKvarhAdvReadi1);
                  } catch (Exception var121) {
                     SKvarhAdvReadi1 = "000000000";
                  }

                  custMRReading_MDI.setMr_kvarh_adv_units_1(SKvarhAdvReadi1);
                  custMRReading_MDI.setMr_mdi_def_load_1(b.substring(201, 210));
                  custMRReading_MDI.setMr_kwh_def_units_1(b.substring(210, 219));
                  custMRReading_MDI.setMr_kvarh_def_units_1(b.substring(219, 228));
                  custMRReading_MDI.setMr_tariff_2(b.substring(228, 230));
                  custMRReading_MDI.setMr_feeder_cd_2(b.substring(230, 236));
                  custMRReading_MDI.setMr_mdi_meter_status_2(b.substring(236, 237));
                  custMRReading_MDI.setMr_mdi_meter_cd_2(b.substring(237, 243));
                  custMRReading_MDI.setMr_mdi_multfact_2(b.substring(243, 254));
                  Double DMdiAdvReadi2 = (double)0.0F;
                  String SMdiAdvReadi2 = b.substring(254, 264);

                  try {
                     DMdiAdvReadi2 = Double.parseDouble(SMdiAdvReadi2);
                  } catch (Exception var120) {
                     SMdiAdvReadi2 = "0000000000";
                  }

                  custMRReading_MDI.setMr_mdi_prs_read_2(SMdiAdvReadi2);
                  custMRReading_MDI.setMr_mdi_prs_cum_read_2(b.substring(264, 275));
                  custMRReading_MDI.setMr_mdi_prv_cum_read_2(b.substring(275, 286));
                  custMRReading_MDI.setMr_mdi_meter_range_2(b.substring(286, 288));
                  custMRReading_MDI.setMr_mdi_reset_no_2(b.substring(288, 291));
                  custMRReading_MDI.setMr_kwh_meter_status_2(b.substring(291, 292));
                  custMRReading_MDI.setMr_kwh_meter_cd_2(b.substring(292, 298));
                  custMRReading_MDI.setMr_kwh_multfact_2(b.substring(298, 308));
                  custMRReading_MDI.setMr_kwh_prs_read_2(b.substring(308, 320));
                  custMRReading_MDI.setMr_kwh_prv_read_2(b.substring(320, 332));
                  custMRReading_MDI.setMr_kwh_meter_range_2(b.substring(332, 334));
                  Double DKwhAdvReadi2 = (double)0.0F;
                  String SKwhAdvReadi2 = b.substring(334, 343);

                  try {
                     DKwhAdvReadi2 = Double.parseDouble(SKwhAdvReadi2);
                  } catch (Exception var119) {
                     SKwhAdvReadi2 = "000000000";
                  }

                  custMRReading_MDI.setMr_kwh_adv_units_2(SKwhAdvReadi2);
                  custMRReading_MDI.setMr_kvarh_meter_status_2(b.substring(343, 344));
                  custMRReading_MDI.setMr_kvarh_meter_cd_2(b.substring(344, 350));
                  custMRReading_MDI.setMr_kvarh_multfact_2(b.substring(350, 360));
                  custMRReading_MDI.setMr_kvarh_prs_read_2(b.substring(360, 372));
                  custMRReading_MDI.setMr_kvarh_prv_read_2(b.substring(372, 384));
                  custMRReading_MDI.setMr_kvarh_meter_range_2(b.substring(384, 386));
                  Double DKvarhAdvReadi2 = (double)0.0F;
                  String SKvarhAdvReadi2 = b.substring(386, 395);

                  try {
                     DKvarhAdvReadi2 = Double.parseDouble(SKvarhAdvReadi2);
                  } catch (Exception var118) {
                     SKvarhAdvReadi2 = "000000000";
                  }

                  custMRReading_MDI.setMr_kvarh_adv_units_2(SKvarhAdvReadi2);
                  custMRReading_MDI.setMr_mdi_def_load_2(b.substring(395, 404));
                  custMRReading_MDI.setMr_kwh_def_units_2(b.substring(404, 413));
                  custMRReading_MDI.setMr_kvarh_def_units_2(b.substring(413, 422));
                  custMRReading_MDI.setMr_tariff_3(b.substring(422, 424));
                  custMRReading_MDI.setMr_feeder_cd_3(b.substring(424, 430));
                  custMRReading_MDI.setMr_mdi_meter_status_3(b.substring(430, 431));
                  custMRReading_MDI.setMr_mdi_meter_cd_3(b.substring(431, 437));
                  custMRReading_MDI.setMr_mdi_multfact_3(b.substring(437, 448));
                  Double DMdiAdvReadi3 = (double)0.0F;
                  String SMdiAdvReadi3 = b.substring(448, 458);

                  try {
                     DMdiAdvReadi3 = Double.parseDouble(SMdiAdvReadi3);
                  } catch (Exception var117) {
                     SMdiAdvReadi3 = "0000000000";
                  }

                  custMRReading_MDI.setMr_mdi_prs_read_3(SMdiAdvReadi3);
                  custMRReading_MDI.setMr_mdi_prs_cum_read_3(b.substring(458, 469));
                  custMRReading_MDI.setMr_mdi_prv_cum_read_3(b.substring(469, 480));
                  custMRReading_MDI.setMr_mdi_meter_range_3(b.substring(480, 482));
                  custMRReading_MDI.setMr_mdi_reset_no_3(b.substring(482, 485));
                  custMRReading_MDI.setMr_kwh_meter_status_3(b.substring(485, 486));
                  custMRReading_MDI.setMr_kwh_meter_cd_3(b.substring(486, 492));
                  custMRReading_MDI.setMr_kwh_multfact_3(b.substring(492, 502));
                  custMRReading_MDI.setMr_kwh_prs_read_3(b.substring(502, 514));
                  custMRReading_MDI.setMr_kwh_prv_read_3(b.substring(514, 526));
                  custMRReading_MDI.setMr_kwh_meter_range_3(b.substring(526, 528));
                  Double DKwhAdvReadi3 = (double)0.0F;
                  String SKwhAdvReadi3 = b.substring(528, 537);

                  try {
                     DKwhAdvReadi3 = Double.parseDouble(SKwhAdvReadi3);
                  } catch (Exception var116) {
                     SKwhAdvReadi3 = "000000000";
                  }

                  custMRReading_MDI.setMr_kwh_adv_units_3(SKwhAdvReadi3);
                  custMRReading_MDI.setMr_kvarh_meter_status_3(b.substring(537, 538));
                  custMRReading_MDI.setMr_kvarh_meter_cd_3(b.substring(538, 544));
                  custMRReading_MDI.setMr_kvarh_multfact_3(b.substring(544, 554));
                  custMRReading_MDI.setMr_kvarh_prs_read_3(b.substring(554, 566));
                  custMRReading_MDI.setMr_kvarh_prv_read_3(b.substring(566, 578));
                  custMRReading_MDI.setMr_kvarh_meter_range_3(b.substring(578, 580));
                  Double DKvarhAdvReadi3 = (double)0.0F;
                  String SKvarhAdvReadi3 = b.substring(580, 589);

                  try {
                     DKvarhAdvReadi3 = Double.parseDouble(SKvarhAdvReadi3);
                  } catch (Exception var115) {
                     SKvarhAdvReadi3 = "000000000";
                  }

                  custMRReading_MDI.setMr_kvarh_adv_units_3(SKvarhAdvReadi3);
                  custMRReading_MDI.setMr_mdi_def_load_3(b.substring(589, 598));
                  custMRReading_MDI.setMr_kwh_def_units_3(b.substring(598, 607));
                  custMRReading_MDI.setMr_kvarh_def_units_3(b.substring(607, 616));
                  custMRReading_MDI.setMr_tariff_4(b.substring(616, 618));
                  custMRReading_MDI.setMr_feeder_cd_4(b.substring(618, 624));
                  custMRReading_MDI.setMr_mdi_meter_status_4(b.substring(624, 625));
                  custMRReading_MDI.setMr_mdi_meter_cd_4(b.substring(625, 631));
                  custMRReading_MDI.setMr_mdi_multfact_4(b.substring(631, 642));
                  Double DMdiAdvReadi4 = (double)0.0F;
                  String SMdiAdvReadi4 = b.substring(642, 652);

                  try {
                     DMdiAdvReadi4 = Double.parseDouble(SMdiAdvReadi4);
                  } catch (Exception var114) {
                     SMdiAdvReadi4 = "0000000000";
                  }

                  custMRReading_MDI.setMr_mdi_prs_read_4(SMdiAdvReadi4);
                  custMRReading_MDI.setMr_mdi_prs_cum_read_4(b.substring(652, 663));
                  custMRReading_MDI.setMr_mdi_prv_cum_read_4(b.substring(663, 674));
                  custMRReading_MDI.setMr_mdi_meter_range_4(b.substring(674, 676));
                  custMRReading_MDI.setMr_mdi_reset_no_4(b.substring(676, 679));
                  custMRReading_MDI.setMr_kwh_meter_status_4(b.substring(679, 680));
                  custMRReading_MDI.setMr_kwh_meter_cd_4(b.substring(680, 686));
                  custMRReading_MDI.setMr_kwh_multfact_4(b.substring(686, 696));
                  custMRReading_MDI.setMr_kwh_prs_read_4(b.substring(696, 708));
                  custMRReading_MDI.setMr_kwh_prv_read_4(b.substring(708, 720));
                  custMRReading_MDI.setMr_kwh_meter_range_4(b.substring(720, 722));
                  Double DKwhAdvReadi4 = (double)0.0F;
                  String SKwhAdvReadi4 = b.substring(722, 731);

                  try {
                     DKwhAdvReadi4 = Double.parseDouble(SKwhAdvReadi4);
                  } catch (Exception var113) {
                     SKwhAdvReadi4 = "000000000";
                  }

                  custMRReading_MDI.setMr_kwh_adv_units_4(SKwhAdvReadi4);
                  custMRReading_MDI.setMr_kvarh_meter_status_4(b.substring(731, 732));
                  custMRReading_MDI.setMr_kvarh_meter_cd_4(b.substring(732, 738));
                  custMRReading_MDI.setMr_kvarh_multfact_4(b.substring(738, 748));
                  custMRReading_MDI.setMr_kvarh_prs_read_4(b.substring(748, 760));
                  custMRReading_MDI.setMr_kvarh_prv_read_4(b.substring(760, 772));
                  custMRReading_MDI.setMr_kvarh_meter_range_4(b.substring(772, 774));
                  Double DKvarhAdvReadi4 = (double)0.0F;
                  String SKvarhAdvReadi4 = b.substring(774, 783);

                  try {
                     DKvarhAdvReadi4 = Double.parseDouble(SKvarhAdvReadi4);
                  } catch (Exception var112) {
                     SKvarhAdvReadi4 = "000000000";
                  }

                  custMRReading_MDI.setMr_kvarh_adv_units_4(SKvarhAdvReadi4);
                  custMRReading_MDI.setMr_mdi_def_load_4(b.substring(783, 792));
                  custMRReading_MDI.setMr_kwh_def_units_4(b.substring(792, 801));
                  custMRReading_MDI.setMr_kvarh_def_units_4(b.substring(801, 810));
                  custMRReading_MDI.setMr_only_kwh_meter(b.substring(810, 811));
                  custMRReading_MDI.setMr_tod_tou_cd(b.substring(811, 812));
                  custMRReading_MDI.setMr_sub_batch(b.substring(812, 814));
                  custMRReading_MDI.setMr_Contact_No(b.substring(814, 826));
                  custMRReading_MDI.setLatitude(b.substring(826, 833));
                  custMRReading_MDI.setLongitude(b.substring(833, 840));
                  custMRReading_MDI.setReaderName(b.substring(840, 870));
                  custMRReading_MDI.setMr_snap_date(b.substring(870, 878));
                  custMRReading_MDI.setMr_snap_time(b.substring(878, 884));
                  custMRReading_MDI.setMr_discrepancy_cd1(b.substring(884, 886));
                  custMRReading_MDI.setMr_discrepancy_cd2(b.substring(886, 888));
                  custMRReading_MDI.setMr_discrepancy_cd3(b.substring(888, 890));
                  custMRReading_MDI.setMr_discrepancy_cd4(b.substring(890, 892));
                  custMRReading_MDI.setMr_discrepancy_cd5(b.substring(892, 894));
                  custMRReading_MDI.setMr_discrepancy_cd6(b.substring(894, 896));
                  custMRReading_MDI.setMr_kwh_prs_backup_read_1(b.substring(896, 908));
                  custMRReading_MDI.setMr_kwh_prs_backup_read_2(b.substring(908, 920));
                  custMRReading_MDI.setMr_kwh_prs_backup_read_3(b.substring(920, 932));
                  custMRReading_MDI.setMr_kwh_prs_backup_read_4(b.substring(932, 944));
                  custMRReading_MDI.setMr_kwh_prs_read_1s(b.substring(944, 956));
                  custMRReading_MDI.setMr_kvarh_prs_read_1s(b.substring(956, 968));
                  custMRReading_MDI.setMr_mdi_prs_read_1s(b.substring(968, 978));
                  custMRReading_MDI.setMr_mdi_prs_cum_read_1s(b.substring(978, 989));
                  custMRReading_MDI.setMr_mdi_reset_no_1s(b.substring(989, 992));
                  custMRReading_MDI.setMr_kwh_meter_status_1s(b.substring(992, 993));
                  custMRReading_MDI.setMr_kwh_prs_read_2s(b.substring(993, 1005));
                  custMRReading_MDI.setMr_kvarh_prs_read_2s(b.substring(1005, 1017));
                  custMRReading_MDI.setMr_mdi_prs_read_2s(b.substring(1017, 1027));
                  custMRReading_MDI.setMr_mdi_prs_cum_read_2s(b.substring(1027, 1038));
                  custMRReading_MDI.setMr_mdi_reset_no_2s(b.substring(1038, 1041));
                  custMRReading_MDI.setMr_kwh_meter_status_2s(b.substring(1041, 1042));
                  custMRReading_MDI.setMr_kwh_prs_read_3s(b.substring(1042, 1054));
                  custMRReading_MDI.setMr_kvarh_prs_read_3s(b.substring(1054, 1066));
                  custMRReading_MDI.setMr_mdi_prs_read_3s(b.substring(1066, 1076));
                  custMRReading_MDI.setMr_mdi_prs_cum_read_3s(b.substring(1076, 1087));
                  custMRReading_MDI.setMr_mdi_reset_no_3s(b.substring(1087, 1090));
                  custMRReading_MDI.setMr_kwh_meter_status_3s(b.substring(1090, 1091));
                  custMRReading_MDI.setMr_kwh_prs_read_4s(b.substring(1091, 1103));
                  custMRReading_MDI.setMr_kvarh_prs_read_4s(b.substring(1103, 1115));
                  custMRReading_MDI.setMr_mdi_prs_read_4s(b.substring(1115, 1125));
                  custMRReading_MDI.setMr_mdi_prs_cum_read_4s(b.substring(1125, 1136));
                  custMRReading_MDI.setMr_mdi_reset_no_4s(b.substring(1136, 1139));
                  custMRReading_MDI.setMr_kwh_meter_status_4s(b.substring(1139, 1140));
                  custMRReading_MDI.setMr_Device_Identity(b.substring(1140, 1142));
                  custMRReading_MDI.setMr_special_code(b.substring(1142, 1144));
                  custMRReading_MDI.setOWNER_NAME(b.substring(1144, 1204));
                  custMRReading_MDI.setOWNER_CNIC_QR(b.substring(1204, 1217));
                  custMRReading_MDI.setOWNER_CNIC_ENTRY(b.substring(1217, 1230));
                  custMRReading_MDI.setOWNER_MOBILE_NO(b.substring(1230, 1242));
                  custMRReading_MDI.setOWNER_ADDRESS(b.substring(1242, 1342));
                  custMRReading_MDI.setOCCUPANT_STATUS(b.substring(1342, 1352));
                  custMRReading_MDI.setOCCUPANT_NAME(b.substring(1352, 1412));
                  custMRReading_MDI.setOCCUPANT_CNIC_QR(b.substring(1412, 1425));
                  custMRReading_MDI.setOCCUPANT_CNIC_ENTRY(b.substring(1425, 1438));
                  custMRReading_MDI.setOCCUPANT_MOBILE_NO(b.substring(1438, 1450));
                  custMRReading_MDI.setOCCUPANT_ADDRESS(b.substring(1450, 1550));
                  System.out.println(" getting values from here ............ down ");
                  System.out.println(" getting values from here ............. down ");
                  System.out.println(" getting values from here ............. down ");
                  CustomerMR_MDI.add(custMRReading_MDI);
                  mr_refno = custMRReading_MDI.getMr_refno();
                  String Str_count = "SELECT COUNT (*) FROM tbl_MDI_MR_PITCIMPORT WHERE MR_DOC_ID_REF =  " + document_id + " and BILLCYC_ID_rEF =  (SELECT BILLCYC_ID  FROM TBL_MD_BILLINGCYCLES where BILLCYC_ISCURRENT = 1)  " + "AND MR_REFNO = NVL(TRIM('" + mr_refno + " '),' ') ";
                  m_userDoc.prt_vid_setQuery(Str_count);
                  int int_count = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
                  if (int_count >= 1) {
                     String deleteQ = " DELETE FROM tbl_MDI_MR_PITCIMPORT WHERE MR_DOC_ID_REF =  " + document_id + " and BILLCYC_ID_rEF =  (SELECT BILLCYC_ID  FROM TBL_MD_BILLINGCYCLES where BILLCYC_ISCURRENT = 1)  " + "AND MR_REFNO = NVL(TRIM('" + mr_refno + " '),' ') ";
                     m_userDoc.prt_vid_setQuery(deleteQ);
                     m_userDoc.pbl_bln_executeQuery();
                  }

                  String insertint = " INSERT INTO tbl_MDI_MR_PITCIMPORT \n   ( \n \tMR_REC_STATUS\t,\n \tMR_RECNO\t,\n \tMR_REFNO\t,\n \tMR_CONSUMERNO\t,\n \tMR_TOTAL_KWH_METERS\t,\n \tMR_SAN_LOAD\t,\n \tMR_CONS_CLASS_CD\t,\n \tMR_TARIFF\t,\n \tMR_FEEDER_CD_1\t,\n \tMR_MDI_METER_STATUS_1\t,\n \tMR_MDI_METER_CD_1\t,\n \tMR_MDI_MULTFACT_1\t,\n \tMR_MDI_PRS_READ_1\t,\n \tMR_MDI_PRS_CUM_READ_1\t,\n \tMR_MDI_PRV_CUM_READ_1\t,\n \tMR_MDI_METER_RANGE_1\t,\n \tMR_MDI_RESET_NO_1\t,\n \tMR_KWH_METER_STATUS_1\t,\n \tMR_KWH_METER_CD_1\t,\n \tMR_KWH_MULTFACT_1\t,\n \tMR_KWH_PRS_READ_1\t,\n \tMR_KWH_PRV_READ_1\t,\n \tMR_KWH_METER_RANGE_1\t,\n \tMR_KWH_ADV_UNITS_1\t,\n \tMR_KVARH_METER_STATUS_1\t,\n \tMR_KVARH_METER_CD_1\t,\n \tMR_KVARH_MULTFACT_1\t,\n \tMR_KVARH_PRS_READ_1\t,\n \tMR_KVARH_PRV_READ_1\t,\n \tMR_KVARH_METER_RANGE_1\t,\n \tMR_KVARH_ADV_UNITS_1\t,\n \tMR_MDI_DEF_LOAD_1\t,\n \tMR_KWH_DEF_UNITS_1\t,\n \tMR_KVARH_DEF_UNITS_1\t,\n \tMR_TARIFF_2\t,\n \tMR_FEEDER_CD_2\t,\n \tMR_MDI_METER_STATUS_2\t,\n \tMR_MDI_METER_CD_2\t,\n \tMR_MDI_MULTFACT_2\t,\n \tMR_MDI_PRS_READ_2\t,\n \tMR_MDI_PRS_CUM_READ_2\t,\n \tMR_MDI_PRV_CUM_READ_2\t,\n \tMR_MDI_METER_RANGE_2\t,\n \tMR_MDI_RESET_NO_2\t,\n \tMR_KWH_METER_STATUS_2\t,\n \tMR_KWH_METER_CD_2\t,\n \tMR_KWH_MULTFACT_2\t,\n \tMR_KWH_PRS_READ_2\t,\n \tMR_KWH_PRV_READ_2\t,\n \tMR_KWH_METER_RANGE_2\t,\n \tMR_KWH_ADV_UNITS_2\t,\n \tMR_KVARH_METER_STATUS_2\t,\n \tMR_KVARH_METER_CD_2\t,\n \tMR_KVARH_MULTFACT_2\t,\n \tMR_KVARH_PRS_READ_2\t,\n \tMR_KVARH_PRV_READ_2\t,\n \tMR_KVARH_METER_RANGE_2\t,\n \tMR_KVARH_ADV_UNITS_2\t,\n \tMR_MDI_DEF_LOAD_2\t,\n \tMR_KWH_DEF_UNITS_2\t,\n \tMR_KVARH_DEF_UNITS_2\t,\n \tMR_TARIFF_3\t,\n \tMR_FEEDER_CD_3\t,\n \tMR_MDI_METER_STATUS_3\t,\n \tMR_MDI_METER_CD_3\t,\n \tMR_MDI_MULTFACT_3\t,\n \tMR_MDI_PRS_READ_3\t,\n \tMR_MDI_PRS_CUM_READ_3\t,\n \tMR_MDI_PRV_CUM_READ_3\t,\n \tMR_MDI_METER_RANGE_3\t,\n \tMR_MDI_RESET_NO_3\t,\n \tMR_KWH_METER_STATUS_3\t,\n \tMR_KWH_METER_CD_3\t,\n \tMR_KWH_MULTFACT_3\t,\n \tMR_KWH_PRS_READ_3\t,\n \tMR_KWH_PRV_READ_3\t,\n \tMR_KWH_METER_RANGE_3\t,\n \tMR_KWH_ADV_UNITS_3\t,\n \tMR_KVARH_METER_STATUS_3\t,\n \tMR_KVARH_METER_CD_3\t,\n \tMR_KVARH_MULTFACT_3\t,\n \tMR_KVARH_PRS_READ_3\t,\n \tMR_KVARH_PRV_READ_3\t,\n \tMR_KVARH_METER_RANGE_3\t,\n \tMR_KVARH_ADV_UNITS_3\t,\n \tMR_MDI_DEF_LOAD_3\t,\n \tMR_KWH_DEF_UNITS_3\t,\n \tMR_KVARH_DEF_UNITS_3\t,\n \tMR_TARIFF_4\t,\n \tMR_FEEDER_CD_4\t,\n \tMR_MDI_METER_STATUS_4\t,\n \tMR_MDI_METER_CD_4\t,\n \tMR_MDI_MULTFACT_4\t,\n \tMR_MDI_PRS_READ_4\t,\n \tMR_MDI_PRS_CUM_READ_4\t,\n \tMR_MDI_PRV_CUM_READ_4\t,\n \tMR_MDI_METER_RANGE_4\t,\n \tMR_MDI_RESET_NO_4\t,\n \tMR_KWH_METER_STATUS_4\t,\n \tMR_KWH_METER_CD_4\t,\n \tMR_KWH_MULTFACT_4\t,\n \tMR_KWH_PRS_READ_4\t,\n \tMR_KWH_PRV_READ_4\t,\n \tMR_KWH_METER_RANGE_4\t,\n \tMR_KWH_ADV_UNITS_4\t,\n \tMR_KVARH_METER_STATUS_4\t,\n \tMR_KVARH_METER_CD_4\t,\n \tMR_KVARH_MULTFACT_4\t,\n \tMR_KVARH_PRS_READ_4\t,\n \tMR_KVARH_PRV_READ_4\t,\n \tMR_KVARH_METER_RANGE_4\t,\n \tMR_KVARH_ADV_UNITS_4\t,\n \tMR_MDI_DEF_LOAD_4\t,\n \tMR_KWH_DEF_UNITS_4\t,\n \tMR_KVARH_DEF_UNITS_4\t,\n \tMR_ONLY_KWH_METER\t,\n \tMR_TOD_TOU_CD\t,\n \tMR_SUB_BATCH\t,\n \tMR_CONTACT_NO\t,\n \tLATITUDE\t,\n \tLONGITUDE\t,\n \tREADERNAME\t,\n \tMR_SNAP_DATE\t,\n \tMR_SNAP_TIME\t,\n \tMR_DISCREPANCY_CD1\t,\n \tMR_DISCREPANCY_CD2\t,\n \tMR_DISCREPANCY_CD3\t,\n \tMR_DISCREPANCY_CD4\t,\n \tMR_DISCREPANCY_CD5\t,\n \tMR_DISCREPANCY_CD6\t,\n \tMR_KWH_PRS_BACKUP_READ_1\t,\n \tMR_KWH_PRS_BACKUP_READ_2\t,\n \tMR_KWH_PRS_BACKUP_READ_3\t,\n \tMR_KWH_PRS_BACKUP_READ_4\t,\n \tMR_KWH_PRS_READ_1S\t,\n \tMR_KVARH_PRS_READ_1S\t,\n \tMR_MDI_PRS_READ_1S\t,\n \tMR_MDI_PRS_CUM_READ_1S\t,\n \tMR_MDI_RESET_NO_1S\t,\n \tMR_KWH_METER_STATUS_1S\t,\n \tMR_KWH_PRS_READ_2S\t,\n \tMR_KVARH_PRS_READ_2S\t,\n \tMR_MDI_PRS_READ_2S\t,\n \tMR_MDI_PRS_CUM_READ_2S\t,\n \tMR_MDI_RESET_NO_2S\t,\n \tMR_KWH_METER_STATUS_2S\t,\n \tMR_KWH_PRS_READ_3S\t,\n \tMR_KVARH_PRS_READ_3S\t,\n \tMR_MDI_PRS_READ_3S\t,\n \tMR_MDI_PRS_CUM_READ_3S\t,\n \tMR_MDI_RESET_NO_3S\t,\n \tMR_KWH_METER_STATUS_3S\t,\n \tMR_KWH_PRS_READ_4S\t,\n \tMR_KVARH_PRS_READ_4S\t,\n \tMR_MDI_PRS_READ_4S\t,\n \tMR_MDI_PRS_CUM_READ_4S\t,\n \tMR_MDI_RESET_NO_4S\t,\n \tMR_KWH_METER_STATUS_4S\t,\n \tMR_DEVICE_IDENTITY\t,\n \tMR_SPECIAL_CODE\t,\n \tOWNER_NAME         \t,\n \tOWNER_CNIC_QR      \t,\n \tOWNER_CNIC_ENTRY   \t,\n \tOWNER_MOBILE_NO    \t,\n \tOWNER_ADDRESS      \t,\n \tOCCUPANT_STATUS    \t,\n \tOCCUPANT_NAME      \t,\n \tOCCUPANT_CNIC_QR   \t,\n \tOCCUPANT_CNIC_ENTRY\t,\n \tOCCUPANT_MOBILE_NO \t,\n \tOCCUPANT_ADDRESS   \t,\n \tBILLCYC_ID_REF\t,\n \tRECORD_ID_REF , MR_DOC_ID_REF\t\n  ) values ( \n  NVL(TRIM('" + custMRReading_MDI.getMr_rec_status() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_recno() + "  '),' '), \n " + " NVL(TRIM('" + mr_refno + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_consumerNo() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_total_kwh_meters() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_san_load() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_cons_class_cd() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tariff() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_feeder_cd_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_status_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_cd_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_multfact_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prv_cum_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_range_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_cd_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_multfact_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prv_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_range_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_adv_units_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_status_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_cd_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_multfact_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prv_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_range_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_adv_units_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_def_load_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_def_units_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_def_units_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tariff_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_feeder_cd_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_status_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_cd_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_multfact_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prv_cum_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_range_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_cd_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_multfact_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prv_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_range_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_adv_units_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_status_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_cd_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_multfact_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prv_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_range_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_adv_units_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_def_load_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_def_units_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_def_units_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tariff_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_feeder_cd_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_status_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_cd_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_multfact_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prv_cum_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_range_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_cd_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_multfact_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prv_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_range_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_adv_units_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_status_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_cd_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_multfact_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prv_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_range_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_adv_units_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_def_load_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_def_units_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_def_units_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tariff_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_feeder_cd_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_status_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_cd_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_multfact_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prv_cum_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_range_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_cd_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_multfact_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prv_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_range_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_adv_units_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_status_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_cd_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_multfact_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prv_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_range_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_adv_units_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_def_load_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_def_units_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_def_units_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_only_kwh_meter() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tod_tou_cd() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_sub_batch() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_Contact_No() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getLatitude() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getLongitude() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getReaderName() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_snap_date() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_snap_time() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd5() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd6() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_backup_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_backup_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_backup_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_backup_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_Device_Identity() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_special_code() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_NAME() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_CNIC_QR() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_CNIC_ENTRY() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_MOBILE_NO() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_ADDRESS() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_STATUS() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_NAME() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_CNIC_QR() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_CNIC_ENTRY() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_MOBILE_NO() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_ADDRESS() + "  '),' '), \n " + " (SELECT BILLCYC_ID  FROM TBL_MD_BILLINGCYCLES where BILLCYC_ISCURRENT = 1) , \n " + " " + rec_id + " , " + document_id + "  ) ";
                  m_userDoc.prt_vid_setQuery(insertint);
                  if (!m_userDoc.pbl_bln_executeQuery()) {
                     return " Not Inserted ---------------------------------  ";
                  }
               }

               if (int_length == 1554) {
                  String mr_refno = " ";
                  String[] mrRecord = new String[7];
                  mrRecord[0] = b.substring(0, 1);
                  mrRecord[1] = b.substring(1, 9);
                  mrRecord[2] = b.substring(9, 23);
                  mrRecord[3] = b.substring(23, 24);
                  mrRecord[4] = b.substring(24, 32);
                  mrRecord[5] = b.substring(32, 33);
                  mrRecord[6] = b.substring(33, 35);
                  System.out.println(" setting value down ............. 1  ");
                  System.out.println(" setting value down ............. 2  ");
                  System.out.println(" setting value down D............. 3  ");
                  custMRReading_MDI.setMr_rec_status(b.substring(0, 1));
                  custMRReading_MDI.setMr_recno(b.substring(1, 10));
                  custMRReading_MDI.setMr_refno(b.substring(10, 24));
                  custMRReading_MDI.setMr_consumerNo(b.substring(17, 24));
                  custMRReading_MDI.setMr_total_kwh_meters(b.substring(24, 25));
                  custMRReading_MDI.setMr_san_load(b.substring(25, 33));
                  custMRReading_MDI.setMr_cons_class_cd(b.substring(33, 34));
                  custMRReading_MDI.setMr_tariff(b.substring(34, 36));
                  custMRReading_MDI.setMr_feeder_cd_1(b.substring(36, 42));
                  custMRReading_MDI.setMr_mdi_meter_status_1(b.substring(42, 43));
                  custMRReading_MDI.setMr_mdi_meter_cd_1(b.substring(43, 49));
                  custMRReading_MDI.setMr_mdi_multfact_1(b.substring(49, 60));
                  Double DMdiAdvReadi1 = (double)0.0F;
                  String SMdiAdvReadi1 = b.substring(60, 70);

                  try {
                     DMdiAdvReadi1 = Double.parseDouble(SMdiAdvReadi1);
                  } catch (Exception var111) {
                     SMdiAdvReadi1 = "0000000000";
                  }

                  custMRReading_MDI.setMr_mdi_prs_read_1(SMdiAdvReadi1);
                  custMRReading_MDI.setMr_mdi_prs_cum_read_1(b.substring(70, 81));
                  custMRReading_MDI.setMr_mdi_prv_cum_read_1(b.substring(81, 92));
                  custMRReading_MDI.setMr_mdi_meter_range_1(b.substring(92, 94));
                  custMRReading_MDI.setMr_mdi_reset_no_1(b.substring(94, 97));
                  custMRReading_MDI.setMr_kwh_meter_status_1(b.substring(97, 98));
                  custMRReading_MDI.setMr_kwh_meter_cd_1(b.substring(98, 104));
                  custMRReading_MDI.setMr_kwh_multfact_1(b.substring(104, 114));
                  custMRReading_MDI.setMr_kwh_prs_read_1(b.substring(114, 126));
                  custMRReading_MDI.setMr_kwh_prv_read_1(b.substring(126, 138));
                  custMRReading_MDI.setMr_kwh_meter_range_1(b.substring(138, 140));
                  Double DKwhAdvReadi1 = (double)0.0F;
                  String SKwhAdvReadi1 = b.substring(140, 149);

                  try {
                     DKwhAdvReadi1 = Double.parseDouble(SKwhAdvReadi1);
                  } catch (Exception var110) {
                     SKwhAdvReadi1 = "000000000";
                  }

                  custMRReading_MDI.setMr_kwh_adv_units_1(SKwhAdvReadi1);
                  custMRReading_MDI.setMr_kvarh_meter_status_1(b.substring(149, 150));
                  custMRReading_MDI.setMr_kvarh_meter_cd_1(b.substring(150, 156));
                  custMRReading_MDI.setMr_kvarh_multfact_1(b.substring(156, 166));
                  custMRReading_MDI.setMr_kvarh_prs_read_1(b.substring(166, 178));
                  custMRReading_MDI.setMr_kvarh_prv_read_1(b.substring(178, 190));
                  custMRReading_MDI.setMr_kvarh_meter_range_1(b.substring(190, 192));
                  Double DKvarhAdvReadi1 = (double)0.0F;
                  String SKvarhAdvReadi1 = b.substring(192, 201);

                  try {
                     DKvarhAdvReadi1 = Double.parseDouble(SKvarhAdvReadi1);
                  } catch (Exception var109) {
                     SKvarhAdvReadi1 = "000000000";
                  }

                  custMRReading_MDI.setMr_kvarh_adv_units_1(SKvarhAdvReadi1);
                  custMRReading_MDI.setMr_mdi_def_load_1(b.substring(201, 210));
                  custMRReading_MDI.setMr_kwh_def_units_1(b.substring(210, 219));
                  custMRReading_MDI.setMr_kvarh_def_units_1(b.substring(219, 228));
                  custMRReading_MDI.setMr_tariff_2(b.substring(228, 230));
                  custMRReading_MDI.setMr_feeder_cd_2(b.substring(230, 236));
                  custMRReading_MDI.setMr_mdi_meter_status_2(b.substring(236, 237));
                  custMRReading_MDI.setMr_mdi_meter_cd_2(b.substring(237, 243));
                  custMRReading_MDI.setMr_mdi_multfact_2(b.substring(243, 254));
                  Double DMdiAdvReadi2 = (double)0.0F;
                  String SMdiAdvReadi2 = b.substring(254, 264);

                  try {
                     DMdiAdvReadi2 = Double.parseDouble(SMdiAdvReadi2);
                  } catch (Exception var108) {
                     SMdiAdvReadi2 = "0000000000";
                  }

                  custMRReading_MDI.setMr_mdi_prs_read_2(SMdiAdvReadi2);
                  custMRReading_MDI.setMr_mdi_prs_cum_read_2(b.substring(264, 275));
                  custMRReading_MDI.setMr_mdi_prv_cum_read_2(b.substring(275, 286));
                  custMRReading_MDI.setMr_mdi_meter_range_2(b.substring(286, 288));
                  custMRReading_MDI.setMr_mdi_reset_no_2(b.substring(288, 291));
                  custMRReading_MDI.setMr_kwh_meter_status_2(b.substring(291, 292));
                  custMRReading_MDI.setMr_kwh_meter_cd_2(b.substring(292, 298));
                  custMRReading_MDI.setMr_kwh_multfact_2(b.substring(298, 308));
                  custMRReading_MDI.setMr_kwh_prs_read_2(b.substring(308, 320));
                  custMRReading_MDI.setMr_kwh_prv_read_2(b.substring(320, 332));
                  custMRReading_MDI.setMr_kwh_meter_range_2(b.substring(332, 334));
                  Double DKwhAdvReadi2 = (double)0.0F;
                  String SKwhAdvReadi2 = b.substring(334, 343);

                  try {
                     DKwhAdvReadi2 = Double.parseDouble(SKwhAdvReadi2);
                  } catch (Exception var107) {
                     SKwhAdvReadi2 = "000000000";
                  }

                  custMRReading_MDI.setMr_kwh_adv_units_2(SKwhAdvReadi2);
                  custMRReading_MDI.setMr_kvarh_meter_status_2(b.substring(343, 344));
                  custMRReading_MDI.setMr_kvarh_meter_cd_2(b.substring(344, 350));
                  custMRReading_MDI.setMr_kvarh_multfact_2(b.substring(350, 360));
                  custMRReading_MDI.setMr_kvarh_prs_read_2(b.substring(360, 372));
                  custMRReading_MDI.setMr_kvarh_prv_read_2(b.substring(372, 384));
                  custMRReading_MDI.setMr_kvarh_meter_range_2(b.substring(384, 386));
                  Double DKvarhAdvReadi2 = (double)0.0F;
                  String SKvarhAdvReadi2 = b.substring(386, 395);

                  try {
                     DKvarhAdvReadi2 = Double.parseDouble(SKvarhAdvReadi2);
                  } catch (Exception var106) {
                     SKvarhAdvReadi2 = "000000000";
                  }

                  custMRReading_MDI.setMr_kvarh_adv_units_2(SKvarhAdvReadi2);
                  custMRReading_MDI.setMr_mdi_def_load_2(b.substring(395, 404));
                  custMRReading_MDI.setMr_kwh_def_units_2(b.substring(404, 413));
                  custMRReading_MDI.setMr_kvarh_def_units_2(b.substring(413, 422));
                  custMRReading_MDI.setMr_tariff_3(b.substring(422, 424));
                  custMRReading_MDI.setMr_feeder_cd_3(b.substring(424, 430));
                  custMRReading_MDI.setMr_mdi_meter_status_3(b.substring(430, 431));
                  custMRReading_MDI.setMr_mdi_meter_cd_3(b.substring(431, 437));
                  custMRReading_MDI.setMr_mdi_multfact_3(b.substring(437, 448));
                  Double DMdiAdvReadi3 = (double)0.0F;
                  String SMdiAdvReadi3 = b.substring(448, 458);

                  try {
                     DMdiAdvReadi3 = Double.parseDouble(SMdiAdvReadi3);
                  } catch (Exception var105) {
                     SMdiAdvReadi3 = "0000000000";
                  }

                  custMRReading_MDI.setMr_mdi_prs_read_3(SMdiAdvReadi3);
                  custMRReading_MDI.setMr_mdi_prs_cum_read_3(b.substring(458, 469));
                  custMRReading_MDI.setMr_mdi_prv_cum_read_3(b.substring(469, 480));
                  custMRReading_MDI.setMr_mdi_meter_range_3(b.substring(480, 482));
                  custMRReading_MDI.setMr_mdi_reset_no_3(b.substring(482, 485));
                  custMRReading_MDI.setMr_kwh_meter_status_3(b.substring(485, 486));
                  custMRReading_MDI.setMr_kwh_meter_cd_3(b.substring(486, 492));
                  custMRReading_MDI.setMr_kwh_multfact_3(b.substring(492, 502));
                  custMRReading_MDI.setMr_kwh_prs_read_3(b.substring(502, 514));
                  custMRReading_MDI.setMr_kwh_prv_read_3(b.substring(514, 526));
                  custMRReading_MDI.setMr_kwh_meter_range_3(b.substring(526, 528));
                  Double DKwhAdvReadi3 = (double)0.0F;
                  String SKwhAdvReadi3 = b.substring(528, 537);

                  try {
                     DKwhAdvReadi3 = Double.parseDouble(SKwhAdvReadi3);
                  } catch (Exception var104) {
                     SKwhAdvReadi3 = "000000000";
                  }

                  custMRReading_MDI.setMr_kwh_adv_units_3(SKwhAdvReadi3);
                  custMRReading_MDI.setMr_kvarh_meter_status_3(b.substring(537, 538));
                  custMRReading_MDI.setMr_kvarh_meter_cd_3(b.substring(538, 544));
                  custMRReading_MDI.setMr_kvarh_multfact_3(b.substring(544, 554));
                  custMRReading_MDI.setMr_kvarh_prs_read_3(b.substring(554, 566));
                  custMRReading_MDI.setMr_kvarh_prv_read_3(b.substring(566, 578));
                  custMRReading_MDI.setMr_kvarh_meter_range_3(b.substring(578, 580));
                  Double DKvarhAdvReadi3 = (double)0.0F;
                  String SKvarhAdvReadi3 = b.substring(580, 589);

                  try {
                     DKvarhAdvReadi3 = Double.parseDouble(SKvarhAdvReadi3);
                  } catch (Exception var103) {
                     SKvarhAdvReadi3 = "000000000";
                  }

                  custMRReading_MDI.setMr_kvarh_adv_units_3(SKvarhAdvReadi3);
                  custMRReading_MDI.setMr_mdi_def_load_3(b.substring(589, 598));
                  custMRReading_MDI.setMr_kwh_def_units_3(b.substring(598, 607));
                  custMRReading_MDI.setMr_kvarh_def_units_3(b.substring(607, 616));
                  custMRReading_MDI.setMr_tariff_4(b.substring(616, 618));
                  custMRReading_MDI.setMr_feeder_cd_4(b.substring(618, 624));
                  custMRReading_MDI.setMr_mdi_meter_status_4(b.substring(624, 625));
                  custMRReading_MDI.setMr_mdi_meter_cd_4(b.substring(625, 631));
                  custMRReading_MDI.setMr_mdi_multfact_4(b.substring(631, 642));
                  Double DMdiAdvReadi4 = (double)0.0F;
                  String SMdiAdvReadi4 = b.substring(642, 652);

                  try {
                     DMdiAdvReadi4 = Double.parseDouble(SMdiAdvReadi4);
                  } catch (Exception var102) {
                     SMdiAdvReadi4 = "0000000000";
                  }

                  custMRReading_MDI.setMr_mdi_prs_read_4(SMdiAdvReadi4);
                  custMRReading_MDI.setMr_mdi_prs_cum_read_4(b.substring(652, 663));
                  custMRReading_MDI.setMr_mdi_prv_cum_read_4(b.substring(663, 674));
                  custMRReading_MDI.setMr_mdi_meter_range_4(b.substring(674, 676));
                  custMRReading_MDI.setMr_mdi_reset_no_4(b.substring(676, 679));
                  custMRReading_MDI.setMr_kwh_meter_status_4(b.substring(679, 680));
                  custMRReading_MDI.setMr_kwh_meter_cd_4(b.substring(680, 686));
                  custMRReading_MDI.setMr_kwh_multfact_4(b.substring(686, 696));
                  custMRReading_MDI.setMr_kwh_prs_read_4(b.substring(696, 708));
                  custMRReading_MDI.setMr_kwh_prv_read_4(b.substring(708, 720));
                  custMRReading_MDI.setMr_kwh_meter_range_4(b.substring(720, 722));
                  Double DKwhAdvReadi4 = (double)0.0F;
                  String SKwhAdvReadi4 = b.substring(722, 731);

                  try {
                     DKwhAdvReadi4 = Double.parseDouble(SKwhAdvReadi4);
                  } catch (Exception var101) {
                     SKwhAdvReadi4 = "000000000";
                  }

                  custMRReading_MDI.setMr_kwh_adv_units_4(SKwhAdvReadi4);
                  custMRReading_MDI.setMr_kvarh_meter_status_4(b.substring(731, 732));
                  custMRReading_MDI.setMr_kvarh_meter_cd_4(b.substring(732, 738));
                  custMRReading_MDI.setMr_kvarh_multfact_4(b.substring(738, 748));
                  custMRReading_MDI.setMr_kvarh_prs_read_4(b.substring(748, 760));
                  custMRReading_MDI.setMr_kvarh_prv_read_4(b.substring(760, 772));
                  custMRReading_MDI.setMr_kvarh_meter_range_4(b.substring(772, 774));
                  Double DKvarhAdvReadi4 = (double)0.0F;
                  String SKvarhAdvReadi4 = b.substring(774, 783);

                  try {
                     DKvarhAdvReadi4 = Double.parseDouble(SKvarhAdvReadi4);
                  } catch (Exception var100) {
                     SKvarhAdvReadi4 = "000000000";
                  }

                  custMRReading_MDI.setMr_kvarh_adv_units_4(SKvarhAdvReadi4);
                  custMRReading_MDI.setMr_mdi_def_load_4(b.substring(783, 792));
                  custMRReading_MDI.setMr_kwh_def_units_4(b.substring(792, 801));
                  custMRReading_MDI.setMr_kvarh_def_units_4(b.substring(801, 810));
                  custMRReading_MDI.setMr_only_kwh_meter(b.substring(810, 811));
                  custMRReading_MDI.setMr_tod_tou_cd(b.substring(811, 812));
                  custMRReading_MDI.setMr_sub_batch(b.substring(812, 814));
                  custMRReading_MDI.setMr_Contact_No(b.substring(814, 826));
                  custMRReading_MDI.setLatitude(b.substring(826, 835));
                  custMRReading_MDI.setLongitude(b.substring(835, 844));
                  custMRReading_MDI.setReaderName(b.substring(844, 874));
                  custMRReading_MDI.setMr_snap_date(b.substring(874, 882));
                  custMRReading_MDI.setMr_snap_time(b.substring(882, 888));
                  custMRReading_MDI.setMr_discrepancy_cd1(b.substring(888, 890));
                  custMRReading_MDI.setMr_discrepancy_cd2(b.substring(890, 892));
                  custMRReading_MDI.setMr_discrepancy_cd3(b.substring(892, 894));
                  custMRReading_MDI.setMr_discrepancy_cd4(b.substring(894, 896));
                  custMRReading_MDI.setMr_discrepancy_cd5(b.substring(896, 898));
                  custMRReading_MDI.setMr_discrepancy_cd6(b.substring(898, 900));
                  custMRReading_MDI.setMr_kwh_prs_backup_read_1(b.substring(900, 912));
                  custMRReading_MDI.setMr_kwh_prs_backup_read_2(b.substring(912, 924));
                  custMRReading_MDI.setMr_kwh_prs_backup_read_3(b.substring(924, 936));
                  custMRReading_MDI.setMr_kwh_prs_backup_read_4(b.substring(936, 948));
                  custMRReading_MDI.setMr_kwh_prs_read_1s(b.substring(948, 960));
                  custMRReading_MDI.setMr_kvarh_prs_read_1s(b.substring(960, 972));
                  custMRReading_MDI.setMr_mdi_prs_read_1s(b.substring(972, 982));
                  custMRReading_MDI.setMr_mdi_prs_cum_read_1s(b.substring(982, 993));
                  custMRReading_MDI.setMr_mdi_reset_no_1s(b.substring(993, 996));
                  custMRReading_MDI.setMr_kwh_meter_status_1s(b.substring(996, 997));
                  custMRReading_MDI.setMr_kwh_prs_read_2s(b.substring(997, 1009));
                  custMRReading_MDI.setMr_kvarh_prs_read_2s(b.substring(1009, 1021));
                  custMRReading_MDI.setMr_mdi_prs_read_2s(b.substring(1021, 1031));
                  custMRReading_MDI.setMr_mdi_prs_cum_read_2s(b.substring(1031, 1042));
                  custMRReading_MDI.setMr_mdi_reset_no_2s(b.substring(1042, 1045));
                  custMRReading_MDI.setMr_kwh_meter_status_2s(b.substring(1045, 1046));
                  custMRReading_MDI.setMr_kwh_prs_read_3s(b.substring(1046, 1058));
                  custMRReading_MDI.setMr_kvarh_prs_read_3s(b.substring(1058, 1070));
                  custMRReading_MDI.setMr_mdi_prs_read_3s(b.substring(1070, 1080));
                  custMRReading_MDI.setMr_mdi_prs_cum_read_3s(b.substring(1080, 1091));
                  custMRReading_MDI.setMr_mdi_reset_no_3s(b.substring(1091, 1094));
                  custMRReading_MDI.setMr_kwh_meter_status_3s(b.substring(1094, 1095));
                  custMRReading_MDI.setMr_kwh_prs_read_4s(b.substring(1095, 1107));
                  custMRReading_MDI.setMr_kvarh_prs_read_4s(b.substring(1107, 1119));
                  custMRReading_MDI.setMr_mdi_prs_read_4s(b.substring(1119, 1129));
                  custMRReading_MDI.setMr_mdi_prs_cum_read_4s(b.substring(1129, 1140));
                  custMRReading_MDI.setMr_mdi_reset_no_4s(b.substring(1140, 1143));
                  custMRReading_MDI.setMr_kwh_meter_status_4s(b.substring(1143, 1144));
                  custMRReading_MDI.setMr_Device_Identity(b.substring(1144, 1146));
                  custMRReading_MDI.setMr_special_code(b.substring(1146, 1148));
                  custMRReading_MDI.setOWNER_NAME(b.substring(1148, 1208));
                  custMRReading_MDI.setOWNER_CNIC_QR(b.substring(1208, 1221));
                  custMRReading_MDI.setOWNER_CNIC_ENTRY(b.substring(1221, 1234));
                  custMRReading_MDI.setOWNER_MOBILE_NO(b.substring(1234, 1246));
                  custMRReading_MDI.setOWNER_ADDRESS(b.substring(1246, 1346));
                  custMRReading_MDI.setOCCUPANT_STATUS(b.substring(1346, 1356));
                  custMRReading_MDI.setOCCUPANT_NAME(b.substring(1356, 1416));
                  custMRReading_MDI.setOCCUPANT_CNIC_QR(b.substring(1416, 1429));
                  custMRReading_MDI.setOCCUPANT_CNIC_ENTRY(b.substring(1429, 1442));
                  custMRReading_MDI.setOCCUPANT_MOBILE_NO(b.substring(1442, 1454));
                  custMRReading_MDI.setOCCUPANT_ADDRESS(b.substring(1454, 1554));
                  CustomerMR_MDI.add(custMRReading_MDI);
                  mr_refno = custMRReading_MDI.getMr_refno();
                  String Str_count = "SELECT COUNT (*) FROM tbl_MDI_MR_PITCIMPORT WHERE MR_DOC_ID_REF =  " + document_id + " and BILLCYC_ID_rEF =  (SELECT BILLCYC_ID  FROM TBL_MD_BILLINGCYCLES where BILLCYC_ISCURRENT = 1)  " + "AND MR_REFNO = NVL(TRIM('" + mr_refno + " '),' ') ";
                  m_userDoc.prt_vid_setQuery(Str_count);
                  int int_count = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
                  if (int_count >= 1) {
                     String deleteQ = " DELETE FROM tbl_MDI_MR_PITCIMPORT WHERE MR_DOC_ID_REF =  " + document_id + " and BILLCYC_ID_rEF =  (SELECT BILLCYC_ID  FROM TBL_MD_BILLINGCYCLES where BILLCYC_ISCURRENT = 1)  " + "AND MR_REFNO = NVL(TRIM('" + mr_refno + " '),' ') ";
                     m_userDoc.prt_vid_setQuery(deleteQ);
                     m_userDoc.pbl_bln_executeQuery();
                  }

                  String insertint = " INSERT INTO tbl_MDI_MR_PITCIMPORT \n   ( \n \tMR_REC_STATUS\t,\n \tMR_RECNO\t,\n \tMR_REFNO\t,\n \tMR_CONSUMERNO\t,\n \tMR_TOTAL_KWH_METERS\t,\n \tMR_SAN_LOAD\t,\n \tMR_CONS_CLASS_CD\t,\n \tMR_TARIFF\t,\n \tMR_FEEDER_CD_1\t,\n \tMR_MDI_METER_STATUS_1\t,\n \tMR_MDI_METER_CD_1\t,\n \tMR_MDI_MULTFACT_1\t,\n \tMR_MDI_PRS_READ_1\t,\n \tMR_MDI_PRS_CUM_READ_1\t,\n \tMR_MDI_PRV_CUM_READ_1\t,\n \tMR_MDI_METER_RANGE_1\t,\n \tMR_MDI_RESET_NO_1\t,\n \tMR_KWH_METER_STATUS_1\t,\n \tMR_KWH_METER_CD_1\t,\n \tMR_KWH_MULTFACT_1\t,\n \tMR_KWH_PRS_READ_1\t,\n \tMR_KWH_PRV_READ_1\t,\n \tMR_KWH_METER_RANGE_1\t,\n \tMR_KWH_ADV_UNITS_1\t,\n \tMR_KVARH_METER_STATUS_1\t,\n \tMR_KVARH_METER_CD_1\t,\n \tMR_KVARH_MULTFACT_1\t,\n \tMR_KVARH_PRS_READ_1\t,\n \tMR_KVARH_PRV_READ_1\t,\n \tMR_KVARH_METER_RANGE_1\t,\n \tMR_KVARH_ADV_UNITS_1\t,\n \tMR_MDI_DEF_LOAD_1\t,\n \tMR_KWH_DEF_UNITS_1\t,\n \tMR_KVARH_DEF_UNITS_1\t,\n \tMR_TARIFF_2\t,\n \tMR_FEEDER_CD_2\t,\n \tMR_MDI_METER_STATUS_2\t,\n \tMR_MDI_METER_CD_2\t,\n \tMR_MDI_MULTFACT_2\t,\n \tMR_MDI_PRS_READ_2\t,\n \tMR_MDI_PRS_CUM_READ_2\t,\n \tMR_MDI_PRV_CUM_READ_2\t,\n \tMR_MDI_METER_RANGE_2\t,\n \tMR_MDI_RESET_NO_2\t,\n \tMR_KWH_METER_STATUS_2\t,\n \tMR_KWH_METER_CD_2\t,\n \tMR_KWH_MULTFACT_2\t,\n \tMR_KWH_PRS_READ_2\t,\n \tMR_KWH_PRV_READ_2\t,\n \tMR_KWH_METER_RANGE_2\t,\n \tMR_KWH_ADV_UNITS_2\t,\n \tMR_KVARH_METER_STATUS_2\t,\n \tMR_KVARH_METER_CD_2\t,\n \tMR_KVARH_MULTFACT_2\t,\n \tMR_KVARH_PRS_READ_2\t,\n \tMR_KVARH_PRV_READ_2\t,\n \tMR_KVARH_METER_RANGE_2\t,\n \tMR_KVARH_ADV_UNITS_2\t,\n \tMR_MDI_DEF_LOAD_2\t,\n \tMR_KWH_DEF_UNITS_2\t,\n \tMR_KVARH_DEF_UNITS_2\t,\n \tMR_TARIFF_3\t,\n \tMR_FEEDER_CD_3\t,\n \tMR_MDI_METER_STATUS_3\t,\n \tMR_MDI_METER_CD_3\t,\n \tMR_MDI_MULTFACT_3\t,\n \tMR_MDI_PRS_READ_3\t,\n \tMR_MDI_PRS_CUM_READ_3\t,\n \tMR_MDI_PRV_CUM_READ_3\t,\n \tMR_MDI_METER_RANGE_3\t,\n \tMR_MDI_RESET_NO_3\t,\n \tMR_KWH_METER_STATUS_3\t,\n \tMR_KWH_METER_CD_3\t,\n \tMR_KWH_MULTFACT_3\t,\n \tMR_KWH_PRS_READ_3\t,\n \tMR_KWH_PRV_READ_3\t,\n \tMR_KWH_METER_RANGE_3\t,\n \tMR_KWH_ADV_UNITS_3\t,\n \tMR_KVARH_METER_STATUS_3\t,\n \tMR_KVARH_METER_CD_3\t,\n \tMR_KVARH_MULTFACT_3\t,\n \tMR_KVARH_PRS_READ_3\t,\n \tMR_KVARH_PRV_READ_3\t,\n \tMR_KVARH_METER_RANGE_3\t,\n \tMR_KVARH_ADV_UNITS_3\t,\n \tMR_MDI_DEF_LOAD_3\t,\n \tMR_KWH_DEF_UNITS_3\t,\n \tMR_KVARH_DEF_UNITS_3\t,\n \tMR_TARIFF_4\t,\n \tMR_FEEDER_CD_4\t,\n \tMR_MDI_METER_STATUS_4\t,\n \tMR_MDI_METER_CD_4\t,\n \tMR_MDI_MULTFACT_4\t,\n \tMR_MDI_PRS_READ_4\t,\n \tMR_MDI_PRS_CUM_READ_4\t,\n \tMR_MDI_PRV_CUM_READ_4\t,\n \tMR_MDI_METER_RANGE_4\t,\n \tMR_MDI_RESET_NO_4\t,\n \tMR_KWH_METER_STATUS_4\t,\n \tMR_KWH_METER_CD_4\t,\n \tMR_KWH_MULTFACT_4\t,\n \tMR_KWH_PRS_READ_4\t,\n \tMR_KWH_PRV_READ_4\t,\n \tMR_KWH_METER_RANGE_4\t,\n \tMR_KWH_ADV_UNITS_4\t,\n \tMR_KVARH_METER_STATUS_4\t,\n \tMR_KVARH_METER_CD_4\t,\n \tMR_KVARH_MULTFACT_4\t,\n \tMR_KVARH_PRS_READ_4\t,\n \tMR_KVARH_PRV_READ_4\t,\n \tMR_KVARH_METER_RANGE_4\t,\n \tMR_KVARH_ADV_UNITS_4\t,\n \tMR_MDI_DEF_LOAD_4\t,\n \tMR_KWH_DEF_UNITS_4\t,\n \tMR_KVARH_DEF_UNITS_4\t,\n \tMR_ONLY_KWH_METER\t,\n \tMR_TOD_TOU_CD\t,\n \tMR_SUB_BATCH\t,\n \tMR_CONTACT_NO\t,\n \tLATITUDE\t,\n \tLONGITUDE\t,\n \tREADERNAME\t,\n \tMR_SNAP_DATE\t,\n \tMR_SNAP_TIME\t,\n \tMR_DISCREPANCY_CD1\t,\n \tMR_DISCREPANCY_CD2\t,\n \tMR_DISCREPANCY_CD3\t,\n \tMR_DISCREPANCY_CD4\t,\n \tMR_DISCREPANCY_CD5\t,\n \tMR_DISCREPANCY_CD6\t,\n \tMR_KWH_PRS_BACKUP_READ_1\t,\n \tMR_KWH_PRS_BACKUP_READ_2\t,\n \tMR_KWH_PRS_BACKUP_READ_3\t,\n \tMR_KWH_PRS_BACKUP_READ_4\t,\n \tMR_KWH_PRS_READ_1S\t,\n \tMR_KVARH_PRS_READ_1S\t,\n \tMR_MDI_PRS_READ_1S\t,\n \tMR_MDI_PRS_CUM_READ_1S\t,\n \tMR_MDI_RESET_NO_1S\t,\n \tMR_KWH_METER_STATUS_1S\t,\n \tMR_KWH_PRS_READ_2S\t,\n \tMR_KVARH_PRS_READ_2S\t,\n \tMR_MDI_PRS_READ_2S\t,\n \tMR_MDI_PRS_CUM_READ_2S\t,\n \tMR_MDI_RESET_NO_2S\t,\n \tMR_KWH_METER_STATUS_2S\t,\n \tMR_KWH_PRS_READ_3S\t,\n \tMR_KVARH_PRS_READ_3S\t,\n \tMR_MDI_PRS_READ_3S\t,\n \tMR_MDI_PRS_CUM_READ_3S\t,\n \tMR_MDI_RESET_NO_3S\t,\n \tMR_KWH_METER_STATUS_3S\t,\n \tMR_KWH_PRS_READ_4S\t,\n \tMR_KVARH_PRS_READ_4S\t,\n \tMR_MDI_PRS_READ_4S\t,\n \tMR_MDI_PRS_CUM_READ_4S\t,\n \tMR_MDI_RESET_NO_4S\t,\n \tMR_KWH_METER_STATUS_4S\t,\n \tMR_DEVICE_IDENTITY\t,\n \tMR_SPECIAL_CODE\t,\n \tOWNER_NAME         \t,\n \tOWNER_CNIC_QR      \t,\n \tOWNER_CNIC_ENTRY   \t,\n \tOWNER_MOBILE_NO    \t,\n \tOWNER_ADDRESS      \t,\n \tOCCUPANT_STATUS    \t,\n \tOCCUPANT_NAME      \t,\n \tOCCUPANT_CNIC_QR   \t,\n \tOCCUPANT_CNIC_ENTRY\t,\n \tOCCUPANT_MOBILE_NO \t,\n \tOCCUPANT_ADDRESS   \t,\n \tBILLCYC_ID_REF\t,\n \tRECORD_ID_REF , MR_DOC_ID_REF\t\n  ) values ( \n  NVL(TRIM('" + custMRReading_MDI.getMr_rec_status() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_recno() + "  '),' '), \n " + " NVL(TRIM('" + mr_refno + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_consumerNo() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_total_kwh_meters() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_san_load() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_cons_class_cd() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tariff() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_feeder_cd_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_status_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_cd_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_multfact_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prv_cum_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_range_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_cd_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_multfact_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prv_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_range_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_adv_units_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_status_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_cd_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_multfact_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prv_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_range_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_adv_units_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_def_load_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_def_units_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_def_units_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tariff_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_feeder_cd_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_status_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_cd_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_multfact_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prv_cum_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_range_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_cd_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_multfact_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prv_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_range_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_adv_units_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_status_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_cd_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_multfact_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prv_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_range_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_adv_units_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_def_load_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_def_units_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_def_units_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tariff_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_feeder_cd_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_status_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_cd_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_multfact_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prv_cum_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_range_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_cd_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_multfact_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prv_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_range_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_adv_units_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_status_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_cd_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_multfact_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prv_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_range_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_adv_units_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_def_load_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_def_units_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_def_units_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tariff_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_feeder_cd_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_status_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_cd_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_multfact_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prv_cum_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_meter_range_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_cd_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_multfact_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prv_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_range_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_adv_units_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_status_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_cd_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_multfact_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prv_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_meter_range_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_adv_units_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_def_load_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_def_units_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_def_units_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_only_kwh_meter() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_tod_tou_cd() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_sub_batch() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_Contact_No() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getLatitude() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getLongitude() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getReaderName() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_snap_date() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_snap_time() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd5() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_discrepancy_cd6() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_backup_read_1() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_backup_read_2() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_backup_read_3() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_backup_read_4() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_1s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_2s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_3s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_prs_read_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kvarh_prs_read_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_read_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_prs_cum_read_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_mdi_reset_no_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_kwh_meter_status_4s() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_Device_Identity() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getMr_special_code() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_NAME() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_CNIC_QR() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_CNIC_ENTRY() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_MOBILE_NO() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOWNER_ADDRESS() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_STATUS() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_NAME() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_CNIC_QR() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_CNIC_ENTRY() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_MOBILE_NO() + "  '),' '), \n " + " NVL(TRIM('" + custMRReading_MDI.getOCCUPANT_ADDRESS() + "  '),' '), \n " + " (SELECT BILLCYC_ID  FROM TBL_MD_BILLINGCYCLES where BILLCYC_ISCURRENT = 1) , \n " + " " + rec_id + " , " + document_id + "  ) ";
                  m_userDoc.prt_vid_setQuery(insertint);
                  if (!m_userDoc.pbl_bln_executeQuery()) {
                     return " Not Inserted ---------------------------------  ";
                  }
               }
            }

            bin.close();
            String str_query = " ";
            str_query = " SELECT  \n \t\t\tCUST_B_ID_REF, \n \t\t\tOU_CODE, \n \t\t\tLPAD(CUST_CONSUMERNO,7,0) CUST_CONSUMERNO, \n \t\t\tUMRMD_ID, \n \t\t\tUMRD_ID, \n \t\t\tUMRMD_SETNO , UMRMD_metercategory , \t\t\tUMRMD_PRESENTREADING , UMRMD_MULTIPLYINGFACTOR , UMRMD_PREVIOUSREADING ,          UMRMD_METERRANGE , UMRD_CUST_ID_REF \n \t\tFROM TBL_MRDETAIL  \n \t\tINNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n \t\tINNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = CUST_OU_ID_REF \n \t\tINNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n \t\tWHERE  NVL(CUST_ISAMR,0)  NOT IN ( 1,2) AND UMRD_DOC_ID_REF = " + document_id + " AND UMRD_VERSION = " + Current_Version + "  AND ABS(CUST_STATUS) <> 2 AND \n " + "       CUST_B_ID_REF =" + batch + " and  OU_CODE = " + subd;
            if (!m_userDoc.pbl_bln_addNewTable("MR_TABLE_MDI", str_query)) {
               System.out.println("**** Error in adding new table MR Import Utility");
               m_userDoc.pbl_vid_removeTable("MR_TABLE");
               return "RtnError: MR Import Failure.";
            }

            int iterate = 0;
            if (!m_userDoc.pbl_bln_StartTransaction()) {
               return "RtnError: MR Import Failure.";
            }

            String deleteQ = "";
            deleteQ = " DELETE FROM TBL_MRLATITUDE_LONGITUDE  WHERE   UMRLL_DOC_ID_REF = " + document_id + "  " + " AND UMRLL_BILLCYC_ID_rEF = " + int_mrbillcyc_id + " ";
            if (!m_userDoc.pbl_bln_AddToTransaction(deleteQ)) {
               System.out.println("Unsuccessfull \t" + deleteQ);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: MR Import Failure....";
            }

            while(true) {
               if (!m_userDoc.pbl_bln_isNextRowAvailable("MR_TABLE_MDI")) {
                  m_userDoc.pbl_vid_removeTable("MR_TABLE_MDI");
                  if (status != 17) {
                     update_query = " update tbl_doc_index set DOC_ISPOSTED = 9  where DOC_ID = " + document_id;
                  } else {
                     update_query = " update tbl_doc_index set DOC_ISPOSTED = 9 where DOC_ID = " + document_id;
                  }
                  break;
               }

               String consumerNo = m_userDoc.pbl_str_getData("MR_TABLE_MDI", "CUST_CONSUMERNO");
               int setno = 1;
               int category = 1;

               try {
                  setno = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "UMRMD_SETNO"));
               } catch (Exception var99) {
                  setno = 1;
               }

               try {
                  category = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "UMRMD_metercategory"));
               } catch (Exception var98) {
                  category = 1;
               }

               int int_cust_id_Ref = 0;

               try {
                  int_cust_id_Ref = Integer.parseInt(m_userDoc.pbl_str_getData("MR_TABLE_MDI", "UMRD_CUST_ID_REF"));
                  System.out.println("int_cust_id_Ref is " + int_cust_id_Ref);
               } catch (Exception var97) {
                  int_cust_id_Ref = 0;
               }

               System.out.println("Consumer no is ==== " + consumerNo);
               System.out.println("CustomerMR_MDI ==== " + CustomerMR_MDI.size());

               for(CustomerMRData_MDI mr : CustomerMR_MDI) {
                  System.out.println("CustomerMR_MDI ==== " + CustomerMR_MDI.size());
                  System.out.println("mr.getConsumerNo() ==== " + mr.getMr_consumerNo());
                  System.out.println("consumerNo ==== " + consumerNo);
                  System.out.println("setno ==== " + setno);
                  if (mr.getMr_consumerNo().equalsIgnoreCase(consumerNo)) {
                     if (setno == 1 && category == 1) {
                        System.out.println("*************  1.1 testing ");

                        try {
                           str_owner_name = mr.getOWNER_NAME();
                        } catch (NullPointerException var96) {
                           str_owner_name = null;
                        }

                        if (str_owner_name != null && (str_owner_name.equals("                                                            ") || str_owner_name.equals("000000000000000000000000000000000000000000000000000000000000") || str_owner_name.trim().equals("0"))) {
                           str_owner_name = null;
                        }

                        System.out.println("*************  2 testing ");

                        try {
                           str_owner_cnic_qr = mr.getOWNER_CNIC_QR();
                        } catch (NullPointerException var95) {
                           str_owner_cnic_qr = null;
                        }

                        if (str_owner_cnic_qr != null && (str_owner_cnic_qr.equals("             ") || str_owner_cnic_qr.equals("0000000000000") || str_owner_cnic_qr.trim().equals("0"))) {
                           str_owner_cnic_qr = null;
                        }

                        try {
                           str_owner_cnic_entry = mr.getOWNER_CNIC_ENTRY();
                        } catch (NullPointerException var94) {
                           str_owner_cnic_entry = null;
                        }

                        if (str_owner_cnic_entry != null && (str_owner_cnic_entry.equals("             ") || str_owner_cnic_entry.equals("0000000000000") || str_owner_cnic_entry.trim().equals("0"))) {
                           str_owner_cnic_entry = null;
                        }

                        try {
                           str_owner_mobile_no = mr.getOWNER_MOBILE_NO();
                        } catch (NullPointerException var93) {
                           str_owner_mobile_no = null;
                        }

                        if (str_owner_mobile_no != null && (str_owner_mobile_no.equals("            ") || str_owner_mobile_no.equals("000000000000") || str_owner_mobile_no.trim().equals("0"))) {
                           str_owner_mobile_no = null;
                        }

                        System.out.println("********___________3 testing ");

                        try {
                           str_owner_address = mr.getOWNER_ADDRESS();
                        } catch (NullPointerException var92) {
                           str_owner_address = null;
                        }

                        if (str_owner_address != null && (str_owner_address.equals("                                                                                                    ") || str_owner_address.equals("0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000") || str_owner_address.trim().equals("0"))) {
                           str_owner_address = null;
                        }

                        System.out.println("********___________4 testing ");

                        try {
                           str_occupant_status = mr.getOCCUPANT_STATUS();
                        } catch (NullPointerException var91) {
                           str_occupant_status = null;
                        }

                        if (str_occupant_status != null && (str_occupant_status.equals("          ") || str_occupant_status.equals("0000000000") || str_occupant_status.trim().equals("0"))) {
                           str_occupant_status = null;
                        }

                        try {
                           str_occupant_name = mr.getOCCUPANT_NAME();
                        } catch (NullPointerException var90) {
                           str_occupant_name = null;
                        }

                        if (str_occupant_name != null && (str_occupant_name.equals("                                                            ") || str_occupant_name.equals("000000000000000000000000000000000000000000000000000000000000") || str_occupant_name.trim().equals("0"))) {
                           str_occupant_name = null;
                        }

                        System.out.println("********___________5 testing ");

                        try {
                           str_occupant_address = mr.getOCCUPANT_ADDRESS();
                        } catch (NullPointerException var89) {
                           str_occupant_address = null;
                        }

                        if (str_occupant_address != null && (str_occupant_address.equals("                                                                                                    ") || str_occupant_address.equals("0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000") || str_occupant_address.trim().equals("0"))) {
                           str_occupant_address = null;
                        }

                        try {
                           str_occupant_cnic_qr = mr.getOWNER_CNIC_QR();
                        } catch (NullPointerException var88) {
                           str_occupant_cnic_qr = null;
                        }

                        if (str_occupant_cnic_qr != null && (str_occupant_cnic_qr.equals("             ") || str_occupant_cnic_qr.equals("0000000000000") || str_occupant_cnic_qr.trim().equals("0"))) {
                           str_occupant_cnic_qr = null;
                        }

                        System.out.println("********___________6 testing ");

                        try {
                           str_occupant_cnic_entry = mr.getOCCUPANT_CNIC_ENTRY();
                        } catch (NullPointerException var87) {
                           str_occupant_cnic_entry = null;
                        }

                        if (str_occupant_cnic_entry != null && (str_occupant_cnic_entry.equals("             ") || str_occupant_cnic_entry.equals("0000000000000") || str_occupant_cnic_entry.trim().equals("0"))) {
                           str_occupant_cnic_entry = null;
                        }

                        try {
                           str_occupant_mobile_no = mr.getOCCUPANT_MOBILE_NO();
                        } catch (NullPointerException var86) {
                           str_occupant_mobile_no = null;
                        }

                        if (str_occupant_mobile_no != null && (str_occupant_mobile_no.equals("            ") || str_occupant_mobile_no.equals("000000000000") || str_occupant_mobile_no.trim().equals("0"))) {
                           str_occupant_mobile_no = null;
                        }

                        String snapdate = mr.getMr_snap_date();
                        String staticNonStatic = "";
                        int_days = 0;
                        if (snapdate.equals("        ") || snapdate.equals("00000000")) {
                           snapdate = null;
                        }

                        if (staticNonStatic.equals(" ")) {
                           staticNonStatic = "9";
                        }

                        String Str_sDAte = "SELECT NVL(DAYSBETWEEN( SYSDATE, TO_DATE(lpad(" + snapdate + ",8,0),'DDMMYYYY')),0)  FROM DUAL";
                        m_userDoc.prt_vid_setQuery(Str_sDAte);

                        try {
                           int_days = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
                        } catch (Exception var85) {
                        }

                        if (int_days < 0 || int_days > 15) {
                           String e = null;
                           return "RtnError: MR Import Failure (invalid snap date against customer id ( " + int_cust_id_Ref + " )).";
                        }

                        deleteQ = " DELETE FROM TBL_MRLATITUDE_LONGITUDE  WHERE   UMRLL_CUST_ID_REF = " + int_cust_id_Ref + "  " + " AND UMRLL_BILLCYC_ID_rEF = " + int_mrbillcyc_id + " ";
                        if (!m_userDoc.pbl_bln_AddToTransaction(deleteQ)) {
                           System.out.println("Unsuccessfull \t" + deleteQ);
                           m_userDoc.pbl_bln_RollbackTransaction();
                           return "RtnError: MR Import Failure....";
                        }

                        String insertint = "";
                        if (int_length == 876 || int_length == 1124) {
                           insertint = " INSERT INTO TBL_MRLATITUDE_LONGITUDE (  \n  UMRLL_CUST_ID_REF,  \n  UMRLL_BILLCYC_ID_REF,  \n  UMRLL_LATITUDE,  \n   UMRLL_LONGITUDE , UMRLL_DOC_ID_REF,UMRLL_SNAP_DATE,UMRLL_METERREADER , UMRLL_PRORATE_SNAP_DATE) \n VALUES ( " + int_cust_id_Ref + " ," + " " + int_mrbillcyc_id + ", " + "  '" + mr.getLatitude() + "' , '" + mr.getLongitude() + "' ," + document_id + " ," + " lpad(" + snapdate + ",8,0) ,'" + mr.getReaderName() + "' , TO_DATE(LPAD(" + snapdate + ",8,0),'DD/MM/YYYY') " + " ) ";
                        }

                        if (int_length == 1550 || int_length == 1554) {
                           insertint = " INSERT INTO TBL_MRLATITUDE_LONGITUDE (  \n  UMRLL_CUST_ID_REF,  \n  UMRLL_BILLCYC_ID_REF,  \n  UMRLL_LATITUDE,  \n  UMRLL_LONGITUDE , UMRLL_DOC_ID_REF, UMRLL_SNAP_DATE, UMRLL_METERREADER , UMRLL_OWNER_NAME , UMRLL_OWNER_CNIC_QR , UMRLL_OWNER_CNIC_ENTRY , UMRLL_OWNER_MOBILE_NO , UMRLL_OWNER_ADDRESS , UMRLL_OCCUPANT_STATUS , UMRLL_OCCUPANT_NAME , UMRLL_OCCUPANT_CNIC_QR , UMRLL_OCCUPANT_CNIC_ENTRY , UMRLL_OCCUPANT_ADDRESS, UMRLL_OCCUPANT_MOBILE_NO  \n   ) \n VALUES ( " + int_cust_id_Ref + " ," + " " + int_mrbillcyc_id + " , " + "  '" + mr.Latitude + "' , '" + mr.Longitude + "' ," + document_id + " , lpad(" + snapdate + ",8,0) ," + "'" + mr.getReaderName().trim() + "'," + (str_owner_name == null ? "NULL" : "'" + str_owner_name.trim() + "'") + " ," + (str_owner_cnic_qr == null ? "NULL" : str_owner_cnic_qr.trim()) + " ," + (str_owner_cnic_entry == null ? "NULL" : str_owner_cnic_entry.trim()) + " ," + (str_owner_mobile_no == null ? "NULL" : "'" + str_owner_mobile_no.trim() + "'") + " ," + (str_owner_address == null ? "NULL" : "'" + str_owner_address.trim() + "'") + " ," + (str_occupant_status == null ? "NULL" : "'" + str_occupant_status.trim() + "'") + " ," + (str_occupant_name == null ? "NULL" : "'" + str_occupant_name.trim() + "'") + " ," + (str_occupant_cnic_qr == null ? "NULL" : "'" + str_occupant_cnic_qr.trim() + "'") + " ," + (str_occupant_cnic_entry == null ? "NULL" : "'" + str_occupant_cnic_entry.trim() + "'") + " ," + (str_occupant_address == null ? "NULL" : "'" + str_occupant_address.trim() + "'") + " ," + (str_occupant_mobile_no == null ? "NULL" : "'" + str_occupant_mobile_no.trim() + "'") + " ) ";
                        }

                        if (!m_userDoc.pbl_bln_AddToTransaction(insertint)) {
                           m_userDoc.pbl_bln_RollbackTransaction();
                           return "RtnError: MR Import Failure.";
                        }
                     }

                     update_query = "   update TBL_MRMETERDETAIL set UMRMD_PRESENTREADING = ( case   \n    when  UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 1  then " + Double.parseDouble(mr.getMr_kwh_prs_read_1()) + " \n " + "    when UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 2 then " + Double.parseDouble(mr.getMr_kvarh_prs_read_1()) + "   \n " + "    when UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 3 then " + Double.parseDouble(mr.getMr_mdi_prs_cum_read_1()) + "\n " + "     when  UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 1  then " + Double.parseDouble(mr.getMr_kwh_prs_read_2()) + " \n " + "     when UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 2 then " + Double.parseDouble(mr.getMr_kvarh_prs_read_2()) + " \n " + "     when UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 3 then " + Double.parseDouble(mr.getMr_mdi_prs_cum_read_2()) + "   \n " + "    When  UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 1  then " + Double.parseDouble(mr.getMr_kwh_prs_read_3()) + " \n " + "    when UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 2 then " + Double.parseDouble(mr.getMr_kvarh_prs_read_3()) + "\n " + "    when UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 3 then " + mr.getMr_mdi_prs_cum_read_3() + "\n " + "    When  UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 1  then " + Double.parseDouble(mr.getMr_kwh_prs_read_4()) + " \n " + "    when UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 2 then " + mr.getMr_kvarh_prs_read_4() + "\n " + "    when UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 3 then " + mr.getMr_mdi_prs_cum_read_4() + " \n " + "   end )  , \n " + "    UMRMD_UNITSADVANCED = ( case  \n " + "    when  UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 1  then " + Double.parseDouble(mr.getMr_kwh_adv_units_1()) + "   \n " + "     when UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 2 then " + Double.parseDouble(mr.getMr_kvarh_adv_units_1()) + "   \n " + "     when UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 3 then " + Double.parseDouble(mr.getMr_mdi_prs_read_1()) + " \n " + "    when  UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 1  then " + Double.parseDouble(mr.getMr_kwh_adv_units_2()) + "   \n " + "     when UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 2 then " + Double.parseDouble(mr.getMr_kvarh_adv_units_2()) + "  \n " + "     when UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 3 then " + Double.parseDouble(mr.getMr_mdi_prs_read_2()) + " \n " + "    when  UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 1  then " + Double.parseDouble(mr.getMr_kwh_adv_units_3()) + "   \n " + "     when UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 2 then " + Double.parseDouble(mr.getMr_kvarh_adv_units_3()) + "   \n " + "     when UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 3 then " + Double.parseDouble(mr.getMr_mdi_prs_read_3()) + " \n " + "    when  UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 1  then " + Double.parseDouble(mr.getMr_kwh_adv_units_4()) + "   \n " + "     when UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 2 then " + Double.parseDouble(mr.getMr_kvarh_adv_units_4()) + "   \n " + "     when UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 3 then " + Double.parseDouble(mr.getMr_mdi_prs_read_4()) + " \n " + "     end ) ,  \n " + "    UMRMD_METERSTATUS = ( case   \n " + "     when  UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 1  then  \tLPAD(NVL(TRIM('" + mr.getMr_kwh_meter_status_1() + " '),0),1,0)  \n " + "    when UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 2 then   \t\tLPAD(NVL(TRIM('" + mr.getMr_kvarh_meter_status_1() + " '),0),1,0) \n " + "    when UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 3 then   \t\tLPAD(NVL(TRIM('" + mr.getMr_mdi_meter_status_1() + " '),0),1,0)  \n " + "     when  UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 1  then   \tLPAD(NVL(TRIM('" + mr.getMr_kwh_meter_status_2() + " '),0),1,0)  \n " + "    when UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 2 then  \t\tLPAD(NVL(TRIM('" + mr.getMr_kvarh_meter_status_2() + " '),0),1,0)  \n " + "    when UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 3 then   \t\tLPAD(NVL(TRIM('" + mr.getMr_mdi_meter_status_2() + " '),0),1,0)  \n " + "     when  UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 1  then   \tLPAD(NVL(TRIM('" + mr.getMr_kwh_meter_status_3() + " '),0),1,0)  \n " + "    when UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 2 then   \t\tLPAD(NVL(TRIM('" + mr.getMr_kvarh_meter_status_3() + " '),0),1,0)  \n " + "    when UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 3 then   \t\tLPAD(NVL(TRIM('" + mr.getMr_mdi_meter_status_3() + " '),0),1,0)  \n " + "     when  UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 1  then   \tLPAD(NVL(TRIM('" + mr.getMr_kwh_meter_status_4() + " '),0),1,0)  \n " + "    when UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 2 then  \t\tLPAD(NVL(TRIM('" + mr.getMr_kvarh_meter_status_4() + " '),0),1,0)  \n " + "    when UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 3 then   \t\tLPAD(NVL(TRIM('" + mr.getMr_mdi_meter_status_4() + " '),0),1,0)  \n " + "    end ),   \n " + "    UMRMD_RESETNO = ( case   \n " + "    when UMRMD_SETNO = 1 and UMRMD_METERCATEGORY = 3 then " + mr.getMr_mdi_reset_no_1() + "  \n " + "    when UMRMD_SETNO = 2 and UMRMD_METERCATEGORY = 3 then " + mr.getMr_mdi_reset_no_2() + "  \n " + "    when UMRMD_SETNO = 3 and UMRMD_METERCATEGORY = 3 then " + mr.getMr_mdi_reset_no_3() + "  \n " + "    when UMRMD_SETNO = 4 and UMRMD_METERCATEGORY = 3 then " + mr.getMr_mdi_reset_no_4() + "  \n " + "    else 0 end )   \n " + "    where umrmd_id  = " + m_userDoc.pbl_str_getData_str("MR_TABLE_MDI", "UMRMD_ID");
                     if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
                        System.out.println("Unsuccessfull\t" + update_query);
                        m_userDoc.pbl_bln_RollbackTransaction();
                        return "RtnError: MR Import Failure.";
                     }

                     System.out.println(" TBL_MRMETERDETAIL Table  updation Successfully here.......****<><><><><><><><><><><><><><><><><><><><><><>...........");
                     break;
                  }
               }

               ++records;
            }

            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: MR Import Failure.";
            }

            if (status != 17) {
               update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
               update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + "," + -Current_Version + ",'MR Under Process (PITC IMPORT) RE IMPORT ',2,2)";
            } else {
               update_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
               update_query = update_query + document_id + " , sysdate, " + m_int_UserID + "," + m_int_OU_ID + ",0,'MR Under Process (PITC IMPORT)',2,2)";
            }

            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: MR Import Failure.";
            }

            System.out.println(" Total Record  = " + int_counter + "  Iteration value is " + iterate);
            update_query = "DELETE FROM MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID = " + rec_id;
            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: MR Import Failure.";
            }

            update_query = "insert into MR_MDI_K_TAB4 ( MR_K_TAB1_ID ,ISOVERLOOKED, \n PREV_RESETNO, \n METER_CAT, \n RESETNO, \n FEEDER, \n TARIFF, \n SANC_LOAD, \n CUSTOMER_ID, \n REF_NO, \n MF,METER_SEQ, \n METER_RANGE, \n PRE_METER_STATUS,  \n PRE_METER_READING, \n CORRES_MONTH_UNITS, \n ISACTIVE, \n CREATED, \n CREATEDBY, \n UPDATED, \n UPDATEDBY, \n AD_CLIENT_ID, \n AD_ORG_ID, \n METER_STATUS, \n PRES_MR, \n UNITS_ADVANCED, \n UNITS_TOBE_BILLED, \n  MR_MDI_K_TAB4_id, \n CUST_STATUS, \n REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS)";
            update_query = update_query + " select   \n " + rec_id + ", \n " + " CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END, \n " + " NVL(UMRMD_PREVIOUS_RESETNO,0), \n " + " case when umrmd_metercategory = 3 then 0 else umrmd_metercategory end, \n " + " UMRMD_RESETNO, \n " + " LPAD(f_code,6,0), \n " + " LPAD(trf_code,2,0), \n " + " cust_load, \n " + " cust_id, \n " + " (LPAD(b_no,2,0)  ||'-'|| ou_code ||'-'||LPAD(cust_consumerno,7,0)), \n " + " UMRMD_MULTIPLYINGFACTOR, \n " + " UMRMD_SETNO, \n " + " UMRMD_METERRANGE as meterRange, \n " + " UMRMD_PREVOUSMETERSTATUS as prev_meter_status, \n " + " UMRMD_PREVIOUSREADING,  \n " + " UMRMD_CORRESPONDINGMONTHUNITS, \n " + " CASE WHEN UMRD_CUSTOMERSTATUS in (-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1 THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0, \n " + " CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END, \n " + " umrmd_presentreading, \n " + " umrmd_unitsadvanced, \n " + " UMRMD_UNITSTOBEBILLED, \n " + " umrmd_id, \n " + " UMRD_CUSTOMERSTATUS, \n " + " MR_K_TAB2_ID.NEXTVAL,UMRMD_VOLTSPHASEWIRES,UMRMD_PREVIOUSMONTHUNITS  ";
            update_query = update_query + " from  tbl_md_customers ";
            update_query = update_query + " ";
            update_query = update_query + " inner join tbl_md_batches on  b_id = cust_b_id_ref and b_no =  " + batch + " ";
            update_query = update_query + " inner join tbl_md_operationunits on ou_id = cust_ou_id_ref and ou_CODE = " + subd + " ";
            update_query = update_query + " inner join tbl_mrdetail on umrd_cust_id_ref = cust_id and umrd_doc_id_ref = " + document_id + " inner join tbl_mrmeterdetail on umrd_id=umrmd_umrd_id_ref inner " + "join tbl_doc_index on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION ";
            update_query = update_query + " inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on UMRMD_F_ID_REF = f_id ";
            if (int_doct_id == 5) {
               update_query = update_query + " Where cust_connectiontype = 2";
               update_query = update_query + " and NVL(UMRMD_METERSTATUS,0) in (0,4,5,6,7,8,9)";
            } else if (int_doct_id == 6) {
               update_query = update_query + " Where cust_connectiontype='3'";
               update_query = update_query + " and NVL(UMRMD_METERSTATUS,0) in (0,4,5,6,7,8,9) ";
            }

            if (!m_userDoc.pbl_bln_AddToTransaction(update_query)) {
               System.out.println("Unsuccessfull\t" + update_query);
               m_userDoc.pbl_bln_RollbackTransaction();
               return "RtnError: MR Import Failure.";
            }
         } catch (Exception e) {
            try {
               bin.close();
            } catch (IOException e1) {
               e1.printStackTrace();
            }

            System.out.println("Exception " + e);
            return "RtnError: " + e;
         }

         if (!m_userDoc.pbl_bln_CommitTransaction()) {
            System.out.println("******** Error in commiting oracle connection ");
            m_userDoc.pbl_bln_RollbackTransaction();
            return "RtnError: MR Import Failure.";
         }
      }

      m_userDoc = new pbl_cls_Document();
      if (int_doct_id == 4) {
         System.out.println("{ ? = call FNC_RECONCILE_MR (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
         String str_return = m_userDoc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR(" + rec_id + "," + document_id + "," + int_doct_id + ") }");
         if (!str_return.equals("1")) {
            System.out.println("MR not Reconcile");
            return "RtnError: Reconcilation Failure\n" + str_return;
         }
      } else {
         System.out.println("{ ? = call FNC_RECONCILE_MR_MDI (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
         if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI(" + rec_id + "," + document_id + "," + int_doct_id + ") }")) {
            System.out.println("MR not Reconcile");
            return "RtnError: Reconcilation Failure";
         }
      }

      m_userDoc = new pbl_cls_Document();
      if (!m_userDoc.pbl_bln_StartTransaction()) {
         System.out.println("Transaction not started.------>pbl_vid_generateMRPreEnter()");
         return "RtnError: Provisional Reconciliation Failure (Import MR).";
      } else if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_PRO_MR(" + document_id + "," + rec_id + ") }")) {
         m_userDoc.pbl_bln_RollbackTransaction();
         return "RtnError: Provisional Reconciliation Failure.";
      } else {
         if (m_userDoc.pbl_bln_CommitTransaction()) {
            System.out.println("CommitTransaction");
         } else if (m_userDoc.pbl_bln_RollbackTransaction()) {
            System.out.println("RollbackTransaction");
            return "RtnError: Provisional Reconciliation Failure.";
         }

         System.out.println("Again Reconcilation ........... ");
         m_userDoc = new pbl_cls_Document();
         if (int_doct_id == 4) {
            System.out.println("2nd time in IF  condition ........... ");
            System.out.println("{ ? = call FNC_RECONCILE_MR (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            String str_return = m_userDoc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR(" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            if (!str_return.equals("1")) {
               System.out.println("MR not Reconcile");
               return "RtnError: Reconcilation Failure\n" + str_return;
            }
         } else {
            System.out.println("2nd time in else  condition ........... ");
            System.out.println("{ ? = call FNC_RECONCILE_MR_MDI (" + rec_id + "," + document_id + "," + int_doct_id + ") }");
            if (!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI(" + rec_id + "," + document_id + "," + int_doct_id + ") }")) {
               System.out.println("MR not Reconcile");
               return "RtnError: Reconcilation Failure";
            }
         }

         return " MR Records SuccessFully Imported .... " + records;
      }
   }

   public String copyData_ofMobileMissMatch(String Source, int record_id, int user_id) {
      String Return = "";
      int batch_id = 0;
      int office = 0;
      System.out.println(" copyData_ofMobileMissMatch Function stated here ...................    ");
      pbl_cls_Document m_userDoc = new pbl_cls_Document();
      int records = 0;
      String selec_filter = "select BATCH , NVL(OFFICE_CODE,0)  from MM_FILTER_TAB1 WHERE TAB1_ID  =  " + record_id;
      m_userDoc.prt_vid_setQuery(selec_filter);
      batch_id = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
      office = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(2));
      int int_counter = 0;
      int countInserted = 0;
      BufferedReader bin = null;

      try {
         new FileInputStream(Source);
         FileReader freader = new FileReader(new File(Source));
         bin = new BufferedReader(freader);
         new ArrayList();
         int count = 0;

         String b;
         while((b = bin.readLine()) != null) {
            ++count;
            System.out.println("length of line is **********************    " + b.length());
            if (b.length() != 14) {
               Return = "RtnError: Mobile Mismatch Reference number record is not valid(" + count + ").";
            }

            String[] mrRecord = new String[]{b.substring(0, 2), b.substring(2, 7), b.substring(7, 14)};
            System.out.println("mrRecord[0] = " + mrRecord[0]);
            System.out.println("mrRecord[1] = " + mrRecord[1]);
            System.out.println("mrRecord[2] = " + mrRecord[2]);
            String STR_MR_DOC_ID = "\tSELECT  MAX(MR_DOC_ID_REF) MR_DOC_ID_REF FROM TBL_MRDOCUMENTS  \n    INNER JOIN VU_SUBDIV_HIERARCHY ON SUBDIV_ID =  MR_OU_ID_rEF  \n     WHERE MR_B_ID_rEF = " + mrRecord[0] + " AND SUBDIV_CODE = " + mrRecord[1] + " AND MR_BILLCYC_ID_REF  = (SELECT BILLCYC_ID  FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) \n";
            m_userDoc.prt_vid_setQuery(STR_MR_DOC_ID);
            int mr_doc_id_ref = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
            String for_ou_count = " SELECT count(*) FROM VU_SUBDIV_HIERARCHY WHERE (SUBDIV_ID = " + office + " OR DIV_ID = " + office + " OR CIR_ID = " + office + " OR REG_ID = " + office + " ) and subdiv_code = " + Integer.parseInt(mrRecord[1]);
            m_userDoc.prt_vid_setQuery(for_ou_count);
            if (Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1)) != 0 && Integer.parseInt(mrRecord[0]) == batch_id && Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1)) > 0) {
               String query_alreadycheck = " SELECT COUNT(*) FROM TBL_MD_MOBILEMISSMATCHES  \n     INNER JOIN VU_SUBDIV_HIERARCHY ON SUBDIV_CODE = MM_OU_CODE  \n     INNER JOIN TBL_MD_CUSTOMERS ON CUST_OU_ID_rEF = SUBDIV_ID AND CUST_CONSUMERNO = MM_CONSUMERNO AND MM_B_NO = CUST_B_ID_rEF \n     WHERE MM_B_NO = " + Integer.parseInt(mrRecord[0]) + " AND MM_CONSUMERNO = " + Integer.parseInt(mrRecord[2]) + " AND   subdiv_code = " + Integer.parseInt(mrRecord[1]) + " AND  (SUBDIV_ID = " + office + " or div_id = " + office + " or cir_id = " + office + " or reg_id = " + office + ") \n ";
               m_userDoc.prt_vid_setQuery(query_alreadycheck);
               ++int_counter;
               if (Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1)) == 0) {
                  String mainCheck = "SELECT count(*) FROM TBL_MD_MOBILEMISSMATCHES WHERE MM_B_NO = " + Integer.parseInt(mrRecord[0]) + " AND MM_CONSUMERNO = " + Integer.parseInt(mrRecord[2]) + " AND   MM_OU_CODE =  " + Integer.parseInt(mrRecord[1]);
                  m_userDoc.prt_vid_setQuery(mainCheck);
                  if (Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1)) == 0) {
                     String str_query = "INSERT INTO TBL_MD_MOBILEMISSMATCHES(MM_B_NO,MM_OU_CODE,MM_CONSUMERNO,MM_BILLCYC_ID_REF,  MM_TIMESTAMP,  MM_USR_ID_REF,  MM_DISCREPANCY_COE,  MM_DOC_ID_REF) VALUES \n(" + mrRecord[0] + "," + mrRecord[1] + "," + mrRecord[2] + " , (SELECT BILLCYC_ID  FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) , SYSDATE," + " " + user_id + " , 0 ," + mr_doc_id_ref + " )";
                     m_userDoc.prt_vid_setQuery(str_query);
                     m_userDoc.pbl_bln_executeQuery();
                     ++countInserted;
                  }
               }
            }
         }

         bin.close();
      } catch (Exception ex) {
         ex.printStackTrace();
      }

      if (int_counter > 0) {
         Return = int_counter + "Records import Successfully ...... ";
      }

      if (int_counter == 0) {
         Return = "No Such Record  on Selected Criteria to import ...... ";
      }

      return Return;
   }

   public String str_getFilePath() {
      String dir = "c:\\";
      File uploaded = CmWebFile.upload("CIBS (Select File)"); // iDempiere: was JFileChooser
      int returnVal = -1;
      returnVal = uploaded == null ? 1 : 0;
      if (returnVal != 0) {
         return "";
      } else {
         File selectedFile = uploaded;
         String str_path = selectedFile.getPath();
         System.out.println("File Path = " + str_path);
         String str_Name = selectedFile.getName();
         System.out.println(str_Name);
         return str_path;
      }
   }
}
