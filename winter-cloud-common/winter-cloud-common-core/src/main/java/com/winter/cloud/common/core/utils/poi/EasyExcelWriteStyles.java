package com.winter.cloud.common.core.utils.poi;

import com.alibaba.excel.write.handler.SheetWriteHandler;
import com.alibaba.excel.write.handler.WriteHandler;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.holder.WriteWorkbookHolder;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.winter.cloud.common.core.annotation.Excel;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.utils.poi.ExcelFieldResolver.FieldMeta;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Name;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFDataValidation;

import java.util.List;

/**
 * EasyExcel 写样式，对齐旧版 POI（OldExcelUtil）默认行为。
 */
public final class EasyExcelWriteStyles
{
    private EasyExcelWriteStyles()
    {
    }

    /**
     * POI-like: grey header + white bold font, thin grey borders, centered content, Arial 10.
     */
    public static HorizontalCellStyleStrategy poiCompatibleStyleStrategy()
    {
        WriteCellStyle headStyle = new WriteCellStyle();
        headStyle.setFillForegroundColor(IndexedColors.GREY_50_PERCENT.getIndex());
        headStyle.setFillPatternType(FillPatternType.SOLID_FOREGROUND);
        headStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        headStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        applyThinGreyBorder(headStyle);
        WriteFont headFont = new WriteFont();
        headFont.setFontName("Arial");
        headFont.setFontHeightInPoints((short) 10);
        headFont.setBold(true);
        headFont.setColor(IndexedColors.WHITE.getIndex());
        headStyle.setWriteFont(headFont);

        WriteCellStyle contentStyle = new WriteCellStyle();
        contentStyle.setFillForegroundColor(IndexedColors.WHITE.getIndex());
        contentStyle.setFillPatternType(FillPatternType.SOLID_FOREGROUND);
        contentStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        contentStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        applyThinGreyBorder(contentStyle);
        WriteFont contentFont = new WriteFont();
        contentFont.setFontName("Arial");
        contentFont.setFontHeightInPoints((short) 10);
        contentFont.setColor(IndexedColors.BLACK.getIndex());
        contentStyle.setWriteFont(contentFont);

        return new HorizontalCellStyleStrategy(headStyle, contentStyle);
    }

    /**
     * Column width + row height + {@link Excel#prompt()}/{@link Excel#combo()} validation.
     *
     * @param metas field metas
     * @param title export title; non-empty means one extra head row before column headers
     */
    public static WriteHandler sheetSetupHandler(List<FieldMeta> metas, String title)
    {
        int dataStartRow = StringUtils.isNotEmpty(title) ? 2 : 1;
        return new SheetSetupHandler(metas, dataStartRow);
    }

    /**
     * Compat: no title row.
     */
    public static WriteHandler columnWidthHandler(List<FieldMeta> metas)
    {
        return sheetSetupHandler(metas, null);
    }

    private static void applyThinGreyBorder(WriteCellStyle style)
    {
        short color = IndexedColors.GREY_50_PERCENT.getIndex();
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setLeftBorderColor(color);
        style.setRightBorderColor(color);
        style.setTopBorderColor(color);
        style.setBottomBorderColor(color);
    }

    private static final class SheetSetupHandler implements SheetWriteHandler
    {
        private final List<FieldMeta> metas;

        private final int dataStartRow;

        private SheetSetupHandler(List<FieldMeta> metas, int dataStartRow)
        {
            this.metas = metas;
            this.dataStartRow = dataStartRow;
        }

        @Override
        public void afterSheetCreate(WriteWorkbookHolder writeWorkbookHolder, WriteSheetHolder writeSheetHolder)
        {
            Sheet sheet = writeSheetHolder.getSheet();
            Workbook workbook = writeWorkbookHolder.getWorkbook();
            sheet.setDefaultRowHeight((short) (14 * 20));
            if (metas == null || metas.isEmpty())
            {
                return;
            }
            int endRow = dataStartRow + 99;
            for (int col = 0; col < metas.size(); col++)
            {
                Excel attr = metas.get(col).excel;
                // 对齐旧版 POI 列宽计算（+0.72）
                if (attr.name().indexOf("注：") >= 0)
                {
                    sheet.setColumnWidth(col, 6000);
                }
                else if (attr.width() > 0)
                {
                    sheet.setColumnWidth(col, (int) ((attr.width() + 0.72) * 256));
                }
                applyPromptOrCombo(workbook, sheet, attr, col, dataStartRow, endRow);
            }
        }

        private void applyPromptOrCombo(Workbook workbook, Sheet sheet, Excel attr, int column, int firstRow, int endRow)
        {
            if (StringUtils.isEmpty(attr.prompt()) && attr.combo().length == 0 && !attr.comboReadDict())
            {
                return;
            }
            String[] comboArray = attr.combo();
            if (attr.comboReadDict())
            {
                comboArray = ExcelConvertUtils.getDictLabelArr(attr.dictType());
            }
            if (comboArray.length > 15 || StringUtils.join(comboArray).length() > 255)
            {
                setXSSFValidationWithHidden(workbook, sheet, comboArray, attr.prompt(), firstRow, endRow, column, column);
            }
            else
            {
                setPromptOrValidation(sheet, comboArray, attr.prompt(), firstRow, endRow, column, column);
            }
        }

        /** 与旧版 OldExcelUtil#setPromptOrValidation 行为一致 */
        private void setPromptOrValidation(Sheet sheet, String[] textlist, String promptContent, int firstRow, int endRow,
                int firstCol, int endCol)
        {
            DataValidationHelper helper = sheet.getDataValidationHelper();
            DataValidationConstraint constraint = textlist.length > 0 ? helper.createExplicitListConstraint(textlist)
                    : helper.createCustomConstraint("DD1");
            CellRangeAddressList regions = new CellRangeAddressList(firstRow, endRow, firstCol, endCol);
            DataValidation dataValidation = helper.createValidation(constraint, regions);
            if (StringUtils.isNotEmpty(promptContent))
            {
                dataValidation.createPromptBox("", promptContent);
                dataValidation.setShowPromptBox(true);
            }
            if (dataValidation instanceof XSSFDataValidation)
            {
                dataValidation.setSuppressDropDownArrow(true);
                dataValidation.setShowErrorBox(true);
            }
            else
            {
                dataValidation.setSuppressDropDownArrow(false);
            }
            sheet.addValidationData(dataValidation);
        }

        /** 与旧版 OldExcelUtil#setXSSFValidationWithHidden 行为一致（长下拉列表） */
        private void setXSSFValidationWithHidden(Workbook wb, Sheet sheet, String[] textlist, String promptContent,
                int firstRow, int endRow, int firstCol, int endCol)
        {
            String hideSheetName = "combo_" + firstCol + "_" + endCol;
            String hideSheetDataName = hideSheetName + "_data";
            Sheet hideSheet = wb.getSheet(hideSheetName);
            if (hideSheet == null)
            {
                hideSheet = wb.createSheet(hideSheetName);
                for (int i = 0; i < textlist.length; i++)
                {
                    hideSheet.createRow(i).createCell(0).setCellValue(textlist[i]);
                }
                Name name = wb.createName();
                name.setNameName(hideSheetDataName);
                name.setRefersToFormula(hideSheetName + "!$A$1:$A$" + textlist.length);
                wb.setSheetHidden(wb.getSheetIndex(hideSheet), true);
            }
            DataValidationHelper helper = sheet.getDataValidationHelper();
            DataValidationConstraint constraint = helper.createFormulaListConstraint(hideSheetDataName);
            CellRangeAddressList regions = new CellRangeAddressList(firstRow, endRow, firstCol, endCol);
            DataValidation dataValidation = helper.createValidation(constraint, regions);
            if (StringUtils.isNotEmpty(promptContent))
            {
                dataValidation.createPromptBox("", promptContent);
                dataValidation.setShowPromptBox(true);
            }
            if (dataValidation instanceof XSSFDataValidation)
            {
                dataValidation.setSuppressDropDownArrow(true);
                dataValidation.setShowErrorBox(true);
            }
            sheet.addValidationData(dataValidation);
        }
    }
}
