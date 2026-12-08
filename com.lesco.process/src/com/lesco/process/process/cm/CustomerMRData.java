// Port of Compiere org.compiere.apps.cm.CustomerMRData, taken from the decompiled Compiere.jar (03 Aug 2026; the team lead source is older). Unchanged except
// the package and the lines marked "iDempiere:" (file / folder chooser = browser upload / download, question boxes, window calls).
package com.lesco.process.process.cm;

public class CustomerMRData {
   private String ref = "";
   private String batchNo = "";
   private String SubdivNo = "";
   private String consumerNo = "";
   private int Document_id = 0;
   private int status = 0;
   private int version = 0;
   private int setno = 1;
   private double kwhStatusSet_1 = (double)0.0F;
   private double kwhReadingSet_1 = (double)0.0F;
   private double unitsAdvancedSet_1 = (double)0.0F;
   public double PresRead = (double)0.0F;
   public double CommuRead = (double)0.0F;
   public double MF = (double)0.0F;
   String snapDate = "";
   String readerName = "";
   public String Latitude = "";
   public String Longitude = "";
   private double kvarhStatusSet_1 = (double)0.0F;
   private double kvarhReadingSet_1 = (double)0.0F;
   private double MDIStatusSet_1 = (double)0.0F;
   private double MDIReadingSet_1 = (double)0.0F;
   private double MDIChargedSet_1 = (double)0.0F;
   private double MDIResetNoSet_1 = (double)0.0F;
   private double kwhStatusSet_2 = (double)0.0F;
   private double kwhReadingSet_2 = (double)0.0F;
   private double kvarhStatusSet_2 = (double)0.0F;
   private double kvarhReadingSet_2 = (double)0.0F;
   private double MDIStatusSet_2 = (double)0.0F;
   private double MDIReadingSet_2 = (double)0.0F;
   private double MDIChargedSet_2 = (double)0.0F;
   private double MDIResetNoSet_2 = (double)0.0F;
   private double kwhStatusSet_3 = (double)0.0F;
   private double kwhReadingSet_3 = (double)0.0F;
   private double kvarhStatusSet_3 = (double)0.0F;
   private double kvarhReadingSet_3 = (double)0.0F;
   private double MDIStatusSet_3 = (double)0.0F;
   private double MDIReadingSet_3 = (double)0.0F;
   private double MDIChargedSet_3 = (double)0.0F;
   private double MDIResetNoSet_3 = (double)0.0F;
   private double kwhStatusSet_4 = (double)0.0F;
   private double kwhReadingSet_4 = (double)0.0F;
   private double kvarhStatusSet_4 = (double)0.0F;
   private double kvarhReadingSet_4 = (double)0.0F;
   private double MDIStatusSet_4 = (double)0.0F;
   private double MDIReadingSet_4 = (double)0.0F;
   private double MDIChargedSet_4 = (double)0.0F;
   private double MDIResetNoSet_4 = (double)0.0F;
   private double TGM_Mdi_Prs_ReadingGedSet_1 = (double)0.0F;
   private double TGM_Mdi_Cumm_ReadingSet_1 = (double)0.0F;
   private double TGM_Mdi_MfSet_1 = (double)0.0F;
   public String str_meterstatic_nonstatic = "";
   public String contactNumber = "";
   public String isApnaReading = "";
   public String rejectionReasons = "";
   public String owner_name = "";
   public String owner_cnic_qr = "";
   public String owner_cnic_entry = "";
   public String owner_mobile_no = "";
   public String owner_address = "";
   public String occupant_status = "";
   public String occupant_name = "";
   public String occupant_cnic_qr = "";
   public String occupant_cnic_entry = "";
   public String occupant_mobile_no = "";
   public String occupant_address = "";
   public String PREMISES_ref_no1 = "";
   public String PREMISES_ref_no2 = "";
   public String PREMISES_ref_no3 = "";
   public String PREMISES_ref_no4 = "";
   public String PREMISES_ref_no5 = "";
   private double dou_isapnareading1 = (double)0.0F;
   private double dou_isapnareading2 = (double)0.0F;
   public String CNICNumber = "";

   public double getUnitsAdvancedSet_1() {
      return this.unitsAdvancedSet_1;
   }

   public void setUnitsAdvancedSet_1(double unitsAdvancedSet_1) {
      this.unitsAdvancedSet_1 = unitsAdvancedSet_1;
   }

   public String getOwner_name() {
      return this.owner_name;
   }

   public void setOwner_name(String owner_name) {
      this.owner_name = owner_name;
   }

   public String getOwner_cnic_qr() {
      return this.owner_cnic_qr;
   }

   public void setOwner_cnic_qr(String owner_cnic_qr) {
      this.owner_cnic_qr = owner_cnic_qr;
   }

   public String getOwner_cnic_entry() {
      return this.owner_cnic_entry;
   }

   public void setOwner_cnic_entry(String owner_cnic_entry) {
      this.owner_cnic_entry = owner_cnic_entry;
   }

   public String getOwner_mobile_no() {
      return this.owner_mobile_no;
   }

   public void setOwner_mobile_no(String owner_mobile_no) {
      this.owner_mobile_no = owner_mobile_no;
   }

   public String getOwner_address() {
      return this.owner_address;
   }

   public void setOwner_address(String owner_address) {
      this.owner_address = owner_address;
   }

   public String getOccupant_status() {
      return this.occupant_status;
   }

   public void setOccupant_status(String occupant_status) {
      this.occupant_status = occupant_status;
   }

   public String getOccupant_name() {
      return this.occupant_name;
   }

   public void setOccupant_name(String occupant_name) {
      this.occupant_name = occupant_name;
   }

   public String getOccupant_cnic_qr() {
      return this.occupant_cnic_qr;
   }

   public void setOccupant_cnic_qr(String occupant_cnic_qr) {
      this.occupant_cnic_qr = occupant_cnic_qr;
   }

   public String getOccupant_cnic_entry() {
      return this.occupant_cnic_entry;
   }

   public void setOccupant_cnic_entry(String occupant_cnic_entry) {
      this.occupant_cnic_entry = occupant_cnic_entry;
   }

   public String getOccupant_mobile_no() {
      return this.occupant_mobile_no;
   }

   public void setOccupant_mobile_no(String occupant_mobile_no) {
      this.occupant_mobile_no = occupant_mobile_no;
   }

   public String getOccupant_address() {
      return this.occupant_address;
   }

   public void setOccupant_address(String occupant_address) {
      this.occupant_address = occupant_address;
   }

   public String getRejectionReasons() {
      return this.rejectionReasons;
   }

   public void setRejectionReasons(String rejectionReasons) {
      this.rejectionReasons = rejectionReasons;
   }

   public String getPREMISES_ref_no1() {
      return this.PREMISES_ref_no1;
   }

   public void setPREMISES_ref_no1(String pREMISES_ref_no1) {
      this.PREMISES_ref_no1 = pREMISES_ref_no1;
   }

   public String getPREMISES_ref_no2() {
      return this.PREMISES_ref_no2;
   }

   public void setPREMISES_ref_no2(String pREMISES_ref_no2) {
      this.PREMISES_ref_no2 = pREMISES_ref_no2;
   }

   public String getPREMISES_ref_no3() {
      return this.PREMISES_ref_no3;
   }

   public void setPREMISES_ref_no3(String pREMISES_ref_no3) {
      this.PREMISES_ref_no3 = pREMISES_ref_no3;
   }

   public String getPREMISES_ref_no4() {
      return this.PREMISES_ref_no4;
   }

   public void setPREMISES_ref_no4(String pREMISES_ref_no4) {
      this.PREMISES_ref_no4 = pREMISES_ref_no4;
   }

   public String getPREMISES_ref_no5() {
      return this.PREMISES_ref_no5;
   }

   public void setPREMISES_ref_no5(String pREMISES_ref_no5) {
      this.PREMISES_ref_no5 = pREMISES_ref_no5;
   }

   public String getIsApnaReading() {
      return this.isApnaReading;
   }

   public void setIsApnaReading(String isApnaReading) {
      this.isApnaReading = isApnaReading;
   }

   public double getDou_isapnareading2() {
      return this.dou_isapnareading2;
   }

   public void setDou_isapnareading2(double dou_isapnareading2) {
      this.dou_isapnareading2 = dou_isapnareading2;
   }

   public double getDou_isapnareading1() {
      return this.dou_isapnareading1;
   }

   public void setDou_isapnareading1(double dou_isapnareading1) {
      this.dou_isapnareading1 = dou_isapnareading1;
   }

   public String getContactNumber() {
      return this.contactNumber;
   }

   public void setContactNumber(String contactNumber) {
      this.contactNumber = contactNumber;
   }

   public String getCNICNumber() {
      return this.CNICNumber;
   }

   public void setCNICNumber(String cNICNumber) {
      this.CNICNumber = cNICNumber;
   }

   public String getStr_meterstatic_nonstatic() {
      return this.str_meterstatic_nonstatic;
   }

   public void setStr_meterstatic_nonstatic(String str_meterstatic_nonstatic) {
      this.str_meterstatic_nonstatic = str_meterstatic_nonstatic;
   }

   public String getRef() {
      return this.ref;
   }

   public int getDocument_id() {
      return this.Document_id;
   }

   public int getSetno() {
      return this.setno;
   }

   public void setSetno(int p_setno) {
      this.setno = p_setno;
   }

   public void setDocument_id(int document_id) {
      this.Document_id = document_id;
   }

   public int getVersion() {
      return this.version;
   }

   public void setVersion(int version) {
      this.version = version;
   }

   public int getStatus() {
      return this.status;
   }

   public void setStatus(int status) {
      this.status = status;
   }

   public String getBatchNo() {
      return this.batchNo;
   }

   public void setBatchNo(String batchNo) {
      this.batchNo = batchNo;
   }

   public String getSubdivNo() {
      return this.SubdivNo;
   }

   public void setSubdivNo(String subdivNo) {
      this.SubdivNo = subdivNo;
   }

   public String getConsumerNo() {
      return this.consumerNo;
   }

   public void setConsumerNo(String consumerNo) {
      this.consumerNo = consumerNo;
   }

   public void setRef(String ref) {
      this.ref = ref;
   }

   public double getKwhStatusSet_1() {
      return this.kwhStatusSet_1;
   }

   public void setKwhStatusSet_1(double kwhStatusSet_1) {
      this.kwhStatusSet_1 = kwhStatusSet_1;
   }

   public double getKwhReadingSet_1() {
      return this.kwhReadingSet_1;
   }

   public void setKwhReadingSet_1(double kwhReadingSet_1) {
      this.kwhReadingSet_1 = kwhReadingSet_1;
   }

   public double getKvarhStatusSet_1() {
      return this.kvarhStatusSet_1;
   }

   public void setKvarhStatusSet_1(double kvarhStatusSet_1) {
      this.kvarhStatusSet_1 = kvarhStatusSet_1;
   }

   public double getKvarhReadingSet_1() {
      return this.kvarhReadingSet_1;
   }

   public void setKvarhReadingSet_1(double kvarhReadingSet_1) {
      this.kvarhReadingSet_1 = kvarhReadingSet_1;
   }

   public double getMDIStatusSet_1() {
      return this.MDIStatusSet_1;
   }

   public void setMDIStatusSet_1(double mDIStatusSet_1) {
      this.MDIStatusSet_1 = mDIStatusSet_1;
   }

   public double getMDIReadingSet_1() {
      return this.MDIReadingSet_1;
   }

   public void setMDIReadingSet_1(double mDIReadingSet_1) {
      this.MDIReadingSet_1 = mDIReadingSet_1;
   }

   public double getMDIChargedSet_1() {
      return this.MDIChargedSet_1;
   }

   public void setMDIChargedSet_1(double mDIChargedSet_1) {
      this.MDIChargedSet_1 = mDIChargedSet_1;
   }

   public double getMDIResetNoSet_1() {
      return this.MDIResetNoSet_1;
   }

   public void setMDIResetNoSet_1(double mDIResetNoSet_1) {
      this.MDIResetNoSet_1 = mDIResetNoSet_1;
   }

   public double getKwhStatusSet_2() {
      return this.kwhStatusSet_2;
   }

   public void setKwhStatusSet_2(double kwhStatusSet_2) {
      this.kwhStatusSet_2 = kwhStatusSet_2;
   }

   public double getKwhReadingSet_2() {
      return this.kwhReadingSet_2;
   }

   public void setKwhReadingSet_2(double kwhReadingSet_2) {
      this.kwhReadingSet_2 = kwhReadingSet_2;
   }

   public double getKvarhStatusSet_2() {
      return this.kvarhStatusSet_2;
   }

   public void setKvarhStatusSet_2(double kvarhStatusSet_2) {
      this.kvarhStatusSet_2 = kvarhStatusSet_2;
   }

   public double getKvarhReadingSet_2() {
      return this.kvarhReadingSet_2;
   }

   public void setKvarhReadingSet_2(double kvarhReadingSet_2) {
      this.kvarhReadingSet_2 = kvarhReadingSet_2;
   }

   public double getMDIStatusSet_2() {
      return this.MDIStatusSet_2;
   }

   public void setMDIStatusSet_2(double mDIStatusSet_2) {
      this.MDIStatusSet_2 = mDIStatusSet_2;
   }

   public double getMDIReadingSet_2() {
      return this.MDIReadingSet_2;
   }

   public void setMDIReadingSet_2(double mDIReadingSet_2) {
      this.MDIReadingSet_2 = mDIReadingSet_2;
   }

   public double getMDIChargedSet_2() {
      return this.MDIChargedSet_2;
   }

   public void setMDIChargedSet_2(double mDIChargedSet_2) {
      this.MDIChargedSet_2 = mDIChargedSet_2;
   }

   public double getMDIResetNoSet_2() {
      return this.MDIResetNoSet_2;
   }

   public void setMDIResetNoSet_2(double mDIResetNoSet_2) {
      this.MDIResetNoSet_2 = mDIResetNoSet_2;
   }

   public double getKwhStatusSet_3() {
      return this.kwhStatusSet_3;
   }

   public void setKwhStatusSet_3(double kwhStatusSet_3) {
      this.kwhStatusSet_3 = kwhStatusSet_3;
   }

   public double getKwhReadingSet_3() {
      return this.kwhReadingSet_3;
   }

   public void setKwhReadingSet_3(double kwhReadingSet_3) {
      this.kwhReadingSet_3 = kwhReadingSet_3;
   }

   public double getKvarhStatusSet_3() {
      return this.kvarhStatusSet_3;
   }

   public void setKvarhStatusSet_3(double kvarhStatusSet_3) {
      this.kvarhStatusSet_3 = kvarhStatusSet_3;
   }

   public double getKvarhReadingSet_3() {
      return this.kvarhReadingSet_3;
   }

   public void setKvarhReadingSet_3(double kvarhReadingSet_3) {
      this.kvarhReadingSet_3 = kvarhReadingSet_3;
   }

   public double getMDIStatusSet_3() {
      return this.MDIStatusSet_3;
   }

   public void setMDIStatusSet_3(double mDIStatusSet_3) {
      this.MDIStatusSet_3 = mDIStatusSet_3;
   }

   public double getMDIReadingSet_3() {
      return this.MDIReadingSet_3;
   }

   public void setMDIReadingSet_3(double mDIReadingSet_3) {
      this.MDIReadingSet_3 = mDIReadingSet_3;
   }

   public double getMDIChargedSet_3() {
      return this.MDIChargedSet_3;
   }

   public void setMDIChargedSet_3(double mDIChargedSet_3) {
      this.MDIChargedSet_3 = mDIChargedSet_3;
   }

   public double getMDIResetNoSet_3() {
      return this.MDIResetNoSet_3;
   }

   public void setMDIResetNoSet_3(double mDIResetNoSet_3) {
      this.MDIResetNoSet_3 = mDIResetNoSet_3;
   }

   public double getKwhStatusSet_4() {
      return this.kwhStatusSet_4;
   }

   public void setKwhStatusSet_4(double kwhStatusSet_4) {
      this.kwhStatusSet_4 = kwhStatusSet_4;
   }

   public double getKwhReadingSet_4() {
      return this.kwhReadingSet_4;
   }

   public void setKwhReadingSet_4(double kwhReadingSet_4) {
      this.kwhReadingSet_4 = kwhReadingSet_4;
   }

   public double getKvarhStatusSet_4() {
      return this.kvarhStatusSet_4;
   }

   public void setKvarhStatusSet_4(double kvarhStatusSet_4) {
      this.kvarhStatusSet_4 = kvarhStatusSet_4;
   }

   public double getKvarhReadingSet_4() {
      return this.kvarhReadingSet_4;
   }

   public void setKvarhReadingSet_4(double kvarhReadingSet_4) {
      this.kvarhReadingSet_4 = kvarhReadingSet_4;
   }

   public double getMDIStatusSet_4() {
      return this.MDIStatusSet_4;
   }

   public void setMDIStatusSet_4(double mDIStatusSet_4) {
      this.MDIStatusSet_4 = mDIStatusSet_4;
   }

   public double getMDIReadingSet_4() {
      return this.MDIReadingSet_4;
   }

   public void setMDIReadingSet_4(double mDIReadingSet_4) {
      this.MDIReadingSet_4 = mDIReadingSet_4;
   }

   public double getMDIChargedSet_4() {
      return this.MDIChargedSet_4;
   }

   public void setMDIChargedSet_4(double mDIChargedSet_4) {
      this.MDIChargedSet_4 = mDIChargedSet_4;
   }

   public double getMDIResetNoSet_4() {
      return this.MDIResetNoSet_4;
   }

   public void setMDIResetNoSet_4(double mDIResetNoSet_4) {
      this.MDIResetNoSet_4 = mDIResetNoSet_4;
   }

   public double getTGM_Mdi_Prs_ReadingGedSet_1() {
      return this.TGM_Mdi_Prs_ReadingGedSet_1;
   }

   public void setTGM_Mdi_Prs_ReadingGedSet_1(double A) {
      this.TGM_Mdi_Prs_ReadingGedSet_1 = A;
   }

   public double getTGM_Mdi_Cumm_ReadingSet_1() {
      return this.TGM_Mdi_Cumm_ReadingSet_1;
   }

   public void setTGM_Mdi_Cumm_ReadingSet_1(double B) {
      this.TGM_Mdi_Cumm_ReadingSet_1 = B;
   }

   public double getTGM_Mdi_MfSet_1() {
      return this.TGM_Mdi_MfSet_1;
   }

   public void setTGM_Mdi_MfSet_1(double C) {
      this.TGM_Mdi_MfSet_1 = C;
   }

   public String get_Latitude() {
      return this.Latitude;
   }

   public void set_Latitude(String Latitude) {
      this.Latitude = Latitude;
   }

   public String get_Longitude() {
      return this.Longitude;
   }

   public void set_Longitude(String Longitude) {
      this.Longitude = Longitude;
   }

   public String get_SnapDate() {
      return this.snapDate;
   }

   public void set_SnapDate(String snapDate) {
      this.snapDate = snapDate;
   }

   public String get_ReaderName() {
      return this.readerName;
   }

   public void set_readerName(String readerName) {
      this.readerName = readerName;
   }
}
