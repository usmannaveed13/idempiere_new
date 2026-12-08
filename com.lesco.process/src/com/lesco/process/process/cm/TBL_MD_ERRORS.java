// Port of Compiere org.compiere.apps.cm.TBL_MD_ERRORS: commented out in E:\cm\TBL_MRCHECKS.java, so taken from the decompiled Compiere.jar (unchanged except the package).
package com.lesco.process.process.cm;

class TBL_MD_ERRORS {
   TBL_MD_ERRORS_ROW[] obj_TBL_MD_ERRORS_ROW = new TBL_MD_ERRORS_ROW[70];

   public TBL_MD_ERRORS() {
      for(int i = 0; i < this.obj_TBL_MD_ERRORS_ROW.length; ++i) {
         this.obj_TBL_MD_ERRORS_ROW[i] = new TBL_MD_ERRORS_ROW();
      }

      this.initialization();
   }

   public void showData() {
      for(int i = 0; i < this.obj_TBL_MD_ERRORS_ROW.length; ++i) {
         System.out.println("INSERT INTO TBL_MD_ERRORS (ERR_ID,ERR_CODE,ERR_CRITICALITY,ERR_DESCRIPTION) VALUES(" + this.obj_TBL_MD_ERRORS_ROW[i].ERR_ID + "," + this.obj_TBL_MD_ERRORS_ROW[i].ERR_CODE + "," + this.obj_TBL_MD_ERRORS_ROW[i].ERR_CRITICALITY + ",'" + this.obj_TBL_MD_ERRORS_ROW[i].ERR_DESCRIPTION + "');");
      }

   }

   public void initialization() {
      this.obj_TBL_MD_ERRORS_ROW[0].ERR_ID = 41;
      this.obj_TBL_MD_ERRORS_ROW[0].ERR_CODE = 3011;
      this.obj_TBL_MD_ERRORS_ROW[0].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[0].ERR_DESCRIPTION = "Heavy Bill. Please confirm it.";
      this.obj_TBL_MD_ERRORS_ROW[1].ERR_ID = 8;
      this.obj_TBL_MD_ERRORS_ROW[1].ERR_CODE = 3014;
      this.obj_TBL_MD_ERRORS_ROW[1].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[1].ERR_DESCRIPTION = "Present meter reading should be provided and units advance should not be provided ";
      this.obj_TBL_MD_ERRORS_ROW[2].ERR_ID = 9;
      this.obj_TBL_MD_ERRORS_ROW[2].ERR_CODE = 3015;
      this.obj_TBL_MD_ERRORS_ROW[2].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[2].ERR_DESCRIPTION = "Present meter reading should be provided and greater than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[3].ERR_ID = 10;
      this.obj_TBL_MD_ERRORS_ROW[3].ERR_CODE = 3016;
      this.obj_TBL_MD_ERRORS_ROW[3].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[3].ERR_DESCRIPTION = "Present meter reading should be provided and less than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[4].ERR_ID = 14;
      this.obj_TBL_MD_ERRORS_ROW[4].ERR_CODE = 3024;
      this.obj_TBL_MD_ERRORS_ROW[4].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[4].ERR_DESCRIPTION = "Present meter reading should not be provided and Units advance should not be provided";
      this.obj_TBL_MD_ERRORS_ROW[5].ERR_ID = 1;
      this.obj_TBL_MD_ERRORS_ROW[5].ERR_CODE = 3001;
      this.obj_TBL_MD_ERRORS_ROW[5].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[5].ERR_DESCRIPTION = "Present meter reading should be provided";
      this.obj_TBL_MD_ERRORS_ROW[6].ERR_ID = 2;
      this.obj_TBL_MD_ERRORS_ROW[6].ERR_CODE = 3002;
      this.obj_TBL_MD_ERRORS_ROW[6].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[6].ERR_DESCRIPTION = "Present meter reading should not be provided";
      this.obj_TBL_MD_ERRORS_ROW[7].ERR_ID = 3;
      this.obj_TBL_MD_ERRORS_ROW[7].ERR_CODE = 3003;
      this.obj_TBL_MD_ERRORS_ROW[7].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[7].ERR_DESCRIPTION = "Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[8].ERR_ID = 4;
      this.obj_TBL_MD_ERRORS_ROW[8].ERR_CODE = 3004;
      this.obj_TBL_MD_ERRORS_ROW[8].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[8].ERR_DESCRIPTION = "Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[9].ERR_ID = 5;
      this.obj_TBL_MD_ERRORS_ROW[9].ERR_CODE = 3005;
      this.obj_TBL_MD_ERRORS_ROW[9].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[9].ERR_DESCRIPTION = "Present meter reading should be greater than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[10].ERR_ID = 6;
      this.obj_TBL_MD_ERRORS_ROW[10].ERR_CODE = 3006;
      this.obj_TBL_MD_ERRORS_ROW[10].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[10].ERR_DESCRIPTION = "Present meter reading should be less than previous\tmeter reading";
      this.obj_TBL_MD_ERRORS_ROW[11].ERR_ID = 7;
      this.obj_TBL_MD_ERRORS_ROW[11].ERR_CODE = 3013;
      this.obj_TBL_MD_ERRORS_ROW[11].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[11].ERR_DESCRIPTION = "Present meter reading and units advance should be provided ";
      this.obj_TBL_MD_ERRORS_ROW[12].ERR_ID = 15;
      this.obj_TBL_MD_ERRORS_ROW[12].ERR_CODE = 3035;
      this.obj_TBL_MD_ERRORS_ROW[12].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[12].ERR_DESCRIPTION = "Units advance should be provided and Present meter\treading should be greater than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[13].ERR_ID = 13;
      this.obj_TBL_MD_ERRORS_ROW[13].ERR_CODE = 3023;
      this.obj_TBL_MD_ERRORS_ROW[13].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[13].ERR_DESCRIPTION = "Present meter reading should not be provided and Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[14].ERR_ID = 16;
      this.obj_TBL_MD_ERRORS_ROW[14].ERR_CODE = 3036;
      this.obj_TBL_MD_ERRORS_ROW[14].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[14].ERR_DESCRIPTION = "Units advance should be provided and Present meter\treading should be less than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[15].ERR_ID = 17;
      this.obj_TBL_MD_ERRORS_ROW[15].ERR_CODE = 3135;
      this.obj_TBL_MD_ERRORS_ROW[15].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[15].ERR_DESCRIPTION = "Present meter reading should be provided and greater than previous meter reading and Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[16].ERR_ID = 18;
      this.obj_TBL_MD_ERRORS_ROW[16].ERR_CODE = 3136;
      this.obj_TBL_MD_ERRORS_ROW[16].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[16].ERR_DESCRIPTION = "Present meter reading should be provided and less than previous meter reading and Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[17].ERR_ID = 19;
      this.obj_TBL_MD_ERRORS_ROW[17].ERR_CODE = 3007;
      this.obj_TBL_MD_ERRORS_ROW[17].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[17].ERR_DESCRIPTION = "Invalid meter status";
      this.obj_TBL_MD_ERRORS_ROW[18].ERR_ID = 20;
      this.obj_TBL_MD_ERRORS_ROW[18].ERR_CODE = 3008;
      this.obj_TBL_MD_ERRORS_ROW[18].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[18].ERR_DESCRIPTION = "Present meter reading should be greater than zero";
      this.obj_TBL_MD_ERRORS_ROW[19].ERR_ID = 21;
      this.obj_TBL_MD_ERRORS_ROW[19].ERR_CODE = 3009;
      this.obj_TBL_MD_ERRORS_ROW[19].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[19].ERR_DESCRIPTION = "Present meter reading should be in meter range";
      this.obj_TBL_MD_ERRORS_ROW[20].ERR_ID = 22;
      this.obj_TBL_MD_ERRORS_ROW[20].ERR_CODE = 3010;
      this.obj_TBL_MD_ERRORS_ROW[20].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[20].ERR_DESCRIPTION = "Units advance should be same as units to be billed";
      this.obj_TBL_MD_ERRORS_ROW[21].ERR_ID = 61;
      this.obj_TBL_MD_ERRORS_ROW[21].ERR_CODE = 3012;
      this.obj_TBL_MD_ERRORS_ROW[21].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[21].ERR_DESCRIPTION = "EST";
      this.obj_TBL_MD_ERRORS_ROW[22].ERR_ID = 62;
      this.obj_TBL_MD_ERRORS_ROW[22].ERR_CODE = 3040;
      this.obj_TBL_MD_ERRORS_ROW[22].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[22].ERR_DESCRIPTION = "Negative advanced units!";
      this.obj_TBL_MD_ERRORS_ROW[23].ERR_ID = 63;
      this.obj_TBL_MD_ERRORS_ROW[23].ERR_CODE = 3041;
      this.obj_TBL_MD_ERRORS_ROW[23].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[23].ERR_DESCRIPTION = "Same to same meter reading";
      this.obj_TBL_MD_ERRORS_ROW[24].ERR_ID = 64;
      this.obj_TBL_MD_ERRORS_ROW[24].ERR_CODE = 3511;
      this.obj_TBL_MD_ERRORS_ROW[24].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[24].ERR_DESCRIPTION = "Heavy Bill. Please confirm it.";
      this.obj_TBL_MD_ERRORS_ROW[25].ERR_ID = 65;
      this.obj_TBL_MD_ERRORS_ROW[25].ERR_CODE = 3514;
      this.obj_TBL_MD_ERRORS_ROW[25].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[25].ERR_DESCRIPTION = "Present meter reading should be provided and units advance should not be provided ";
      this.obj_TBL_MD_ERRORS_ROW[26].ERR_ID = 66;
      this.obj_TBL_MD_ERRORS_ROW[26].ERR_CODE = 3515;
      this.obj_TBL_MD_ERRORS_ROW[26].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[26].ERR_DESCRIPTION = "Present meter reading should be provided and greater than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[27].ERR_ID = 67;
      this.obj_TBL_MD_ERRORS_ROW[27].ERR_CODE = 3516;
      this.obj_TBL_MD_ERRORS_ROW[27].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[27].ERR_DESCRIPTION = "Present meter reading should be provided and less than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[28].ERR_ID = 68;
      this.obj_TBL_MD_ERRORS_ROW[28].ERR_CODE = 3524;
      this.obj_TBL_MD_ERRORS_ROW[28].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[28].ERR_DESCRIPTION = "Present meter reading should not be provided and Units advance should not be provided";
      this.obj_TBL_MD_ERRORS_ROW[29].ERR_ID = 69;
      this.obj_TBL_MD_ERRORS_ROW[29].ERR_CODE = 3501;
      this.obj_TBL_MD_ERRORS_ROW[29].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[29].ERR_DESCRIPTION = "Present meter reading should be provided";
      this.obj_TBL_MD_ERRORS_ROW[30].ERR_ID = 70;
      this.obj_TBL_MD_ERRORS_ROW[30].ERR_CODE = 3502;
      this.obj_TBL_MD_ERRORS_ROW[30].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[30].ERR_DESCRIPTION = "Present meter reading should not be provided";
      this.obj_TBL_MD_ERRORS_ROW[31].ERR_ID = 71;
      this.obj_TBL_MD_ERRORS_ROW[31].ERR_CODE = 3503;
      this.obj_TBL_MD_ERRORS_ROW[31].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[31].ERR_DESCRIPTION = "Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[32].ERR_ID = 72;
      this.obj_TBL_MD_ERRORS_ROW[32].ERR_CODE = 3504;
      this.obj_TBL_MD_ERRORS_ROW[32].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[32].ERR_DESCRIPTION = "Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[33].ERR_ID = 73;
      this.obj_TBL_MD_ERRORS_ROW[33].ERR_CODE = 3505;
      this.obj_TBL_MD_ERRORS_ROW[33].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[33].ERR_DESCRIPTION = "Present meter reading should be greater than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[34].ERR_ID = 74;
      this.obj_TBL_MD_ERRORS_ROW[34].ERR_CODE = 3506;
      this.obj_TBL_MD_ERRORS_ROW[34].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[34].ERR_DESCRIPTION = "Present meter reading should be less than previous\tmeter reading";
      this.obj_TBL_MD_ERRORS_ROW[35].ERR_ID = 75;
      this.obj_TBL_MD_ERRORS_ROW[35].ERR_CODE = 3513;
      this.obj_TBL_MD_ERRORS_ROW[35].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[35].ERR_DESCRIPTION = "Present meter reading and units advance should be provided ";
      this.obj_TBL_MD_ERRORS_ROW[36].ERR_ID = 76;
      this.obj_TBL_MD_ERRORS_ROW[36].ERR_CODE = 3535;
      this.obj_TBL_MD_ERRORS_ROW[36].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[36].ERR_DESCRIPTION = "Units advance should be provided and Present meter\treading should be greater than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[37].ERR_ID = 77;
      this.obj_TBL_MD_ERRORS_ROW[37].ERR_CODE = 3523;
      this.obj_TBL_MD_ERRORS_ROW[37].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[37].ERR_DESCRIPTION = "Present meter reading should not be provided and Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[38].ERR_ID = 78;
      this.obj_TBL_MD_ERRORS_ROW[38].ERR_CODE = 3536;
      this.obj_TBL_MD_ERRORS_ROW[38].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[38].ERR_DESCRIPTION = "Units advance should be provided and Present meter\treading should be less than previous meter reading";
      this.obj_TBL_MD_ERRORS_ROW[39].ERR_ID = 79;
      this.obj_TBL_MD_ERRORS_ROW[39].ERR_CODE = 3635;
      this.obj_TBL_MD_ERRORS_ROW[39].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[39].ERR_DESCRIPTION = "Present meter reading should be provided and greater than previous meter reading and Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[40].ERR_ID = 80;
      this.obj_TBL_MD_ERRORS_ROW[40].ERR_CODE = 3636;
      this.obj_TBL_MD_ERRORS_ROW[40].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[40].ERR_DESCRIPTION = "Present meter reading should be provided and less than previous meter reading and Units advance should be provided";
      this.obj_TBL_MD_ERRORS_ROW[41].ERR_ID = 81;
      this.obj_TBL_MD_ERRORS_ROW[41].ERR_CODE = 3507;
      this.obj_TBL_MD_ERRORS_ROW[41].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[41].ERR_DESCRIPTION = "Invalid meter status";
      this.obj_TBL_MD_ERRORS_ROW[42].ERR_ID = 82;
      this.obj_TBL_MD_ERRORS_ROW[42].ERR_CODE = 3508;
      this.obj_TBL_MD_ERRORS_ROW[42].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[42].ERR_DESCRIPTION = "Present meter reading should be greater than zero";
      this.obj_TBL_MD_ERRORS_ROW[43].ERR_ID = 83;
      this.obj_TBL_MD_ERRORS_ROW[43].ERR_CODE = 3509;
      this.obj_TBL_MD_ERRORS_ROW[43].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[43].ERR_DESCRIPTION = "Present meter reading should be in meter range";
      this.obj_TBL_MD_ERRORS_ROW[44].ERR_ID = 84;
      this.obj_TBL_MD_ERRORS_ROW[44].ERR_CODE = 3510;
      this.obj_TBL_MD_ERRORS_ROW[44].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[44].ERR_DESCRIPTION = "Units advance should be same as units to be billed";
      this.obj_TBL_MD_ERRORS_ROW[45].ERR_ID = 85;
      this.obj_TBL_MD_ERRORS_ROW[45].ERR_CODE = 3512;
      this.obj_TBL_MD_ERRORS_ROW[45].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[45].ERR_DESCRIPTION = "EST";
      this.obj_TBL_MD_ERRORS_ROW[46].ERR_ID = 86;
      this.obj_TBL_MD_ERRORS_ROW[46].ERR_CODE = 3540;
      this.obj_TBL_MD_ERRORS_ROW[46].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[46].ERR_DESCRIPTION = "Negative advanced units!";
      this.obj_TBL_MD_ERRORS_ROW[47].ERR_ID = 87;
      this.obj_TBL_MD_ERRORS_ROW[47].ERR_CODE = 3541;
      this.obj_TBL_MD_ERRORS_ROW[47].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[47].ERR_DESCRIPTION = "Same to same meter reading";
      this.obj_TBL_MD_ERRORS_ROW[48].ERR_ID = 89;
      this.obj_TBL_MD_ERRORS_ROW[48].ERR_CODE = 3542;
      this.obj_TBL_MD_ERRORS_ROW[48].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[48].ERR_DESCRIPTION = "Crurrent ResetNo is less than previous ResetNo";
      this.obj_TBL_MD_ERRORS_ROW[49].ERR_ID = 90;
      this.obj_TBL_MD_ERRORS_ROW[49].ERR_CODE = 3543;
      this.obj_TBL_MD_ERRORS_ROW[49].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[49].ERR_DESCRIPTION = "Please enter resetno of mdi meter";
      this.obj_TBL_MD_ERRORS_ROW[50].ERR_ID = 91;
      this.obj_TBL_MD_ERRORS_ROW[50].ERR_CODE = 3544;
      this.obj_TBL_MD_ERRORS_ROW[50].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[50].ERR_DESCRIPTION = "Negative Resetno";
      this.obj_TBL_MD_ERRORS_ROW[51].ERR_ID = 92;
      this.obj_TBL_MD_ERRORS_ROW[51].ERR_CODE = 3545;
      this.obj_TBL_MD_ERRORS_ROW[51].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[51].ERR_DESCRIPTION = "Multiple reset(s) in same month";
      this.obj_TBL_MD_ERRORS_ROW[52].ERR_ID = 93;
      this.obj_TBL_MD_ERRORS_ROW[52].ERR_CODE = 3546;
      this.obj_TBL_MD_ERRORS_ROW[52].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[52].ERR_DESCRIPTION = "Same to same resetno";
      this.obj_TBL_MD_ERRORS_ROW[53].ERR_ID = 94;
      this.obj_TBL_MD_ERRORS_ROW[53].ERR_CODE = 3547;
      this.obj_TBL_MD_ERRORS_ROW[53].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[53].ERR_DESCRIPTION = "Cumulative MDI should be provided";
      this.obj_TBL_MD_ERRORS_ROW[54].ERR_ID = 95;
      this.obj_TBL_MD_ERRORS_ROW[54].ERR_CODE = 3548;
      this.obj_TBL_MD_ERRORS_ROW[54].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[54].ERR_DESCRIPTION = "Current MDI should be provided";
      this.obj_TBL_MD_ERRORS_ROW[55].ERR_ID = 96;
      this.obj_TBL_MD_ERRORS_ROW[55].ERR_CODE = 3549;
      this.obj_TBL_MD_ERRORS_ROW[55].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[55].ERR_DESCRIPTION = "Blank Record";
      this.obj_TBL_MD_ERRORS_ROW[56].ERR_ID = 97;
      this.obj_TBL_MD_ERRORS_ROW[56].ERR_CODE = 3042;
      this.obj_TBL_MD_ERRORS_ROW[56].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[56].ERR_DESCRIPTION = "Unit charging criteria corresponding month";
      this.obj_TBL_MD_ERRORS_ROW[57].ERR_ID = 98;
      this.obj_TBL_MD_ERRORS_ROW[57].ERR_CODE = 3043;
      this.obj_TBL_MD_ERRORS_ROW[57].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[57].ERR_DESCRIPTION = "Unit charging criteria twelve month average";
      this.obj_TBL_MD_ERRORS_ROW[58].ERR_ID = 99;
      this.obj_TBL_MD_ERRORS_ROW[58].ERR_CODE = 3552;
      this.obj_TBL_MD_ERRORS_ROW[58].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[58].ERR_DESCRIPTION = "MDI charged should be same as (Prs.Cum - Prv.Cum)";
      this.obj_TBL_MD_ERRORS_ROW[59].ERR_ID = 100;
      this.obj_TBL_MD_ERRORS_ROW[59].ERR_CODE = 3553;
      this.obj_TBL_MD_ERRORS_ROW[59].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[59].ERR_DESCRIPTION = "Present Cum-MDI is less than previous Cum-MDI.";
      this.obj_TBL_MD_ERRORS_ROW[60].ERR_ID = 101;
      this.obj_TBL_MD_ERRORS_ROW[60].ERR_CODE = 3554;
      this.obj_TBL_MD_ERRORS_ROW[60].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[60].ERR_DESCRIPTION = "In-appropriate Reset No.";
      this.obj_TBL_MD_ERRORS_ROW[61].ERR_ID = 102;
      this.obj_TBL_MD_ERRORS_ROW[61].ERR_CODE = 3044;
      this.obj_TBL_MD_ERRORS_ROW[61].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[61].ERR_DESCRIPTION = "Meter replacement data not provided";
      this.obj_TBL_MD_ERRORS_ROW[62].ERR_ID = 103;
      this.obj_TBL_MD_ERRORS_ROW[62].ERR_CODE = 3045;
      this.obj_TBL_MD_ERRORS_ROW[62].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[62].ERR_DESCRIPTION = "Disconnected customer: Final MR not available.";
      this.obj_TBL_MD_ERRORS_ROW[63].ERR_ID = 104;
      this.obj_TBL_MD_ERRORS_ROW[63].ERR_CODE = 3046;
      this.obj_TBL_MD_ERRORS_ROW[63].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[63].ERR_DESCRIPTION = "Disconnected customer through ERO: Final MR not available.";
      this.obj_TBL_MD_ERRORS_ROW[64].ERR_ID = 105;
      this.obj_TBL_MD_ERRORS_ROW[64].ERR_CODE = 3047;
      this.obj_TBL_MD_ERRORS_ROW[64].ERR_CRITICALITY = 1;
      this.obj_TBL_MD_ERRORS_ROW[64].ERR_DESCRIPTION = "MCO Exists but Meter replacement status not provided.";
      this.obj_TBL_MD_ERRORS_ROW[65].ERR_ID = 106;
      this.obj_TBL_MD_ERRORS_ROW[65].ERR_CODE = 3050;
      this.obj_TBL_MD_ERRORS_ROW[65].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[65].ERR_DESCRIPTION = "High Limit";
      this.obj_TBL_MD_ERRORS_ROW[66].ERR_ID = 107;
      this.obj_TBL_MD_ERRORS_ROW[66].ERR_CODE = 3051;
      this.obj_TBL_MD_ERRORS_ROW[66].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[66].ERR_DESCRIPTION = "Low Limit";
      this.obj_TBL_MD_ERRORS_ROW[67].ERR_ID = 108;
      this.obj_TBL_MD_ERRORS_ROW[67].ERR_CODE = 3048;
      this.obj_TBL_MD_ERRORS_ROW[67].ERR_CRITICALITY = 0;
      this.obj_TBL_MD_ERRORS_ROW[67].ERR_DESCRIPTION = "MCO Not Exists but Meter replacement status provided.";
   }

   public int getErrorCriticality(int error_id) {
      for(int i = 0; i < this.obj_TBL_MD_ERRORS_ROW.length; ++i) {
         if (this.obj_TBL_MD_ERRORS_ROW[i].ERR_CODE == error_id) {
            return this.obj_TBL_MD_ERRORS_ROW[i].ERR_CRITICALITY;
         }
      }

      return -1;
   }

   public int getErrorID(int error_code) {
      for(int i = 0; i < this.obj_TBL_MD_ERRORS_ROW.length; ++i) {
         if (this.obj_TBL_MD_ERRORS_ROW[i].ERR_CODE == error_code) {
            return this.obj_TBL_MD_ERRORS_ROW[i].ERR_ID;
         }
      }

      return -1;
   }

   public String pbl_str_getErrorDescription(int error_id) {
      for(int i = 0; i < this.obj_TBL_MD_ERRORS_ROW.length; ++i) {
         if (this.obj_TBL_MD_ERRORS_ROW[i].ERR_ID == error_id) {
            return this.obj_TBL_MD_ERRORS_ROW[i].ERR_DESCRIPTION;
         }
      }

      return "";
   }
}
