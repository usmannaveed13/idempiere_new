// Port of Compiere org.compiere.apps.cm.TBL_MRCHECKERRORS: commented out in E:\cm\TBL_MRCHECKS.java, so taken from the decompiled Compiere.jar (unchanged except the package).
package com.lesco.process.process.cm;

class TBL_MRCHECKERRORS {
   TBL_MRCHECKERRORS_ROW[] obj_TBL_MRCHECKERRORS_ROW = new TBL_MRCHECKERRORS_ROW[6];

   public TBL_MRCHECKERRORS() {
      for(int i = 0; i < this.obj_TBL_MRCHECKERRORS_ROW.length; ++i) {
         this.obj_TBL_MRCHECKERRORS_ROW[i] = new TBL_MRCHECKERRORS_ROW();
      }

      this.obj_TBL_MRCHECKERRORS_ROW[0].TBL_MRERRORS_ID = 1;
      this.obj_TBL_MRCHECKERRORS_ROW[0].COL1 = 0;
      this.obj_TBL_MRCHECKERRORS_ROW[0].COL2 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[0].COL3 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[1].TBL_MRERRORS_ID = 2;
      this.obj_TBL_MRCHECKERRORS_ROW[1].COL1 = 1;
      this.obj_TBL_MRCHECKERRORS_ROW[1].COL2 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[1].COL3 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[2].TBL_MRERRORS_ID = 3;
      this.obj_TBL_MRCHECKERRORS_ROW[2].COL1 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[2].COL2 = 0;
      this.obj_TBL_MRCHECKERRORS_ROW[2].COL3 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[3].TBL_MRERRORS_ID = 4;
      this.obj_TBL_MRCHECKERRORS_ROW[3].COL1 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[3].COL2 = 1;
      this.obj_TBL_MRCHECKERRORS_ROW[3].COL3 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[4].TBL_MRERRORS_ID = 5;
      this.obj_TBL_MRCHECKERRORS_ROW[4].COL1 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[4].COL2 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[4].COL3 = 0;
      this.obj_TBL_MRCHECKERRORS_ROW[5].TBL_MRERRORS_ID = 6;
      this.obj_TBL_MRCHECKERRORS_ROW[5].COL1 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[5].COL2 = -1;
      this.obj_TBL_MRCHECKERRORS_ROW[5].COL3 = 1;
   }

   public int getCol1(int index) {
      return index == 0 ? this.obj_TBL_MRCHECKERRORS_ROW[0].TBL_MRERRORS_ID : this.obj_TBL_MRCHECKERRORS_ROW[1].TBL_MRERRORS_ID;
   }

   public int getCol2(int index) {
      return index == 0 ? this.obj_TBL_MRCHECKERRORS_ROW[2].TBL_MRERRORS_ID : this.obj_TBL_MRCHECKERRORS_ROW[3].TBL_MRERRORS_ID;
   }

   public int getCol3(int index) {
      System.out.println("int getCol3 " + index);
      return index == 0 ? this.obj_TBL_MRCHECKERRORS_ROW[4].TBL_MRERRORS_ID : this.obj_TBL_MRCHECKERRORS_ROW[5].TBL_MRERRORS_ID;
   }
}
