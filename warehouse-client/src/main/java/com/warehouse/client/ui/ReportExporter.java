package com.warehouse.client.ui;

import javax.print.PrintService;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.Destination;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Font;
import java.awt.print.Printable;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ReportExporter {
    private static final String NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String NS_REL  = "http://schemas.openxmlformats.org/package/2006/relationships";
    private static final String NS_W    = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String XML_HEAD = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";
    private static final String FONT_CN = "宋体";

    // 私有构造，工具类不可实例化
    private ReportExporter() {}

    // 导出Word文档，m报表f目标文件
    public static void exportDocx(ReportModel m, File f) throws Exception {
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
            put(z, "[Content_Types].xml", docxTypes());
            put(z, "_rels/.rels", rootRels("word/document.xml"));
            put(z, "word/document.xml", documentXml(m));
        }
    }

    // 导出Excel工作簿，m报表f目标文件
    public static void exportXlsx(ReportModel m, File f) throws Exception {
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
            put(z, "[Content_Types].xml", xlsxTypes());
            put(z, "_rels/.rels", rootRels("xl/workbook.xml"));
            put(z, "xl/workbook.xml", workbookXml());
            put(z, "xl/_rels/workbook.xml.rels", workbookRels());
            put(z, "xl/styles.xml", stylesXml());
            put(z, "xl/worksheets/sheet1.xml", sheetXml(m));
        }
    }

    // 导出PDF文件，m报表f目标文件
    public static String exportPdf(ReportModel m, File f) throws Exception {
        List<PrintService> printers = pdfPrinters();
        if (printers.isEmpty()) {
            return "本机未检测到 PDF 打印机，可先导出 Word 再另存为 PDF";
        }
        Printable printable = buildTable(m).getPrintable(JTable.PrintMode.FIT_WIDTH,
                new MessageFormat(m.getTitle()), new MessageFormat("第 {0} 页"));
        for (PrintService ps : printers) {
            try {
                if (f.exists() && !f.delete()) continue;
                PrinterJob job = PrinterJob.getPrinterJob();
                job.setPrintService(ps);
                job.setJobName(m.getTitle());
                job.setPrintable(printable, job.defaultPage());
                PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
                attrs.add(new Destination(f.toURI()));
                job.print(attrs);
                if (f.exists() && f.length() > 0) {
                    return "已导出 PDF：" + f.getName() + "（打印机：" + ps.getName() + "）";
                }
            } catch (Exception ignored) {
            }
        }
        if (f.exists() && f.length() == 0) f.delete();
        return "PDF 打印机未生成有效文件，请改用「导出 Word」后在 Word/WPS 中另存为 PDF";
    }

    // 打印报表，m为报表模型
    public static String print(ReportModel m) throws Exception {
        boolean done = buildTable(m).print(JTable.PrintMode.FIT_WIDTH,
                new MessageFormat(m.getTitle()), new MessageFormat("第 {0} 页"));
        return done ? "已发送到打印机" : "已取消打印";
    }

    // 构建打印表格，m为报表模型
    private static JTable buildTable(ReportModel m) {
        Object[][] data = new Object[m.getRows().size()][m.getHeaders().length];
        for (int i = 0; i < m.getRows().size(); i++) {
            Object[] src = m.getRows().get(i);
            for (int j = 0; j < m.getHeaders().length; j++) {
                data[i][j] = j < src.length ? src[j] : "";
            }
        }
        JTable t = new JTable(new DefaultTableModel(data, m.getHeaders()));
        t.setFont(new Font(FONT_CN, Font.PLAIN, 11));
        t.setRowHeight(22);
        t.getTableHeader().setFont(new Font(FONT_CN, Font.BOLD, 11));
        t.setSize(t.getPreferredSize());
        return t;
    }

    // 查找PDF打印机列表，无参数
    private static List<PrintService> pdfPrinters() {
        List<PrintService> out = new ArrayList<>();
        PrintService preferred = null;
        for (PrintService ps : PrinterJob.lookupPrintServices()) {
            String name = ps.getName().toLowerCase();
            if (!name.contains("pdf")) continue;
            if (name.contains("microsoft")) preferred = ps;
            else out.add(ps);
        }
        if (preferred != null) out.add(0, preferred);
        return out;
    }

    // 生成Word内容类型，无参数
    private static String docxTypes() {
        return XML_HEAD +
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/word/document.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>" +
            "</Types>";
    }

    // 生成Excel内容类型，无参数
    private static String xlsxTypes() {
        return XML_HEAD +
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/xl/workbook.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
            "<Override PartName=\"/xl/worksheets/sheet1.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
            "<Override PartName=\"/xl/styles.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
            "</Types>";
    }

    // 生成根关系，target为目标部件
    private static String rootRels(String target) {
        return XML_HEAD + "<Relationships xmlns=\"" + NS_REL + "\">" +
            "<Relationship Id=\"rId1\" " +
            "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" " +
            "Target=\"" + target + "\"/></Relationships>";
    }

    // 生成Excel工作簿，无参数
    private static String workbookXml() {
        return XML_HEAD + "<workbook xmlns=\"" + NS_MAIN + "\" " +
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<sheets><sheet name=\"报表\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>";
    }

    // 生成工作簿关系，无参数
    private static String workbookRels() {
        return XML_HEAD + "<Relationships xmlns=\"" + NS_REL + "\">" +
            "<Relationship Id=\"rId1\" " +
            "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" " +
            "Target=\"worksheets/sheet1.xml\"/>" +
            "<Relationship Id=\"rId2\" " +
            "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" " +
            "Target=\"styles.xml\"/></Relationships>";
    }

    // 生成Excel样式表，无参数
    private static String stylesXml() {
        return XML_HEAD + "<styleSheet xmlns=\"" + NS_MAIN + "\">" +
            "<fonts count=\"3\">" +
              "<font><sz val=\"11\"/><name val=\"" + FONT_CN + "\"/></font>" +
              "<font><b/><sz val=\"14\"/><name val=\"" + FONT_CN + "\"/></font>" +
              "<font><b/><sz val=\"11\"/><name val=\"" + FONT_CN + "\"/></font>" +
            "</fonts>" +
            "<fills count=\"3\">" +
              "<fill><patternFill patternType=\"none\"/></fill>" +
              "<fill><patternFill patternType=\"gray125\"/></fill>" +
              "<fill><patternFill patternType=\"solid\">" +
                "<fgColor rgb=\"FFDCE6F1\"/><bgColor indexed=\"64\"/></patternFill></fill>" +
            "</fills>" +
            "<borders count=\"2\">" +
              "<border><left/><right/><top/><bottom/><diagonal/></border>" +
              "<border>" +
                "<left style=\"thin\"><color rgb=\"FF808080\"/></left>" +
                "<right style=\"thin\"><color rgb=\"FF808080\"/></right>" +
                "<top style=\"thin\"><color rgb=\"FF808080\"/></top>" +
                "<bottom style=\"thin\"><color rgb=\"FF808080\"/></bottom>" +
                "<diagonal/>" +
              "</border>" +
            "</borders>" +
            "<cellStyleXfs count=\"1\">" +
              "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
            "<cellXfs count=\"5\">" +
              "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
              "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" " +
                "applyFont=\"1\"><alignment horizontal=\"center\"/></xf>" +
              "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"2\" borderId=\"1\" xfId=\"0\" " +
                "applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\">" +
                "<alignment horizontal=\"center\" vertical=\"center\"/></xf>" +
              "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" " +
                "applyBorder=\"1\"><alignment vertical=\"center\"/></xf>" +
              "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" " +
                "applyAlignment=\"1\"><alignment horizontal=\"center\"/></xf>" +
            "</cellXfs>" +
            "</styleSheet>";
    }

    // 生成工作表XML，m为报表模型
    private static String sheetXml(ReportModel m) {
        int n = m.getHeaders().length;
        StringBuilder b = new StringBuilder(XML_HEAD);
        b.append("<worksheet xmlns=\"").append(NS_MAIN).append("\">");
        b.append("<sheetViews><sheetView workbookViewId=\"0\"/></sheetViews>");
        b.append("<sheetFormatPr defaultRowHeight=\"18\"/>");
        b.append("<cols><col min=\"1\" max=\"").append(n)
         .append("\" width=\"20\" customWidth=\"1\"/></cols>");
        b.append("<sheetData>");
        int r = 1;
        b.append(titleRow(r++, n, esc(m.getTitle()), 1));
        b.append(titleRow(r++, n, esc(m.getSubtitle()), 4));
        b.append("<row r=\"").append(r).append("\" ht=\"22\" customHeight=\"1\">");
        for (int i = 0; i < n; i++) {
            b.append("<c r=\"").append(colName(i + 1)).append(r)
             .append("\" s=\"2\" t=\"inlineStr\"><is><t>")
             .append(esc(m.getHeaders()[i])).append("</t></is></c>");
        }
        b.append("</row>");
        r++;
        for (Object[] row : m.getRows()) {
            b.append("<row r=\"").append(r).append("\">");
            for (int i = 0; i < n; i++) {
                Object v = i < row.length ? row[i] : "";
                b.append(cell(colName(i + 1) + r, v, 3));
            }
            b.append("</row>");
            r++;
        }
        for (String note : m.getNotes()) {
            b.append("<row r=\"").append(r).append("\"><c r=\"A").append(r)
             .append("\" s=\"0\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
             .append(esc(note)).append("</t></is></c></row>");
            r++;
        }
        b.append("</sheetData>");
        b.append("<mergeCells count=\"2\">")
         .append("<mergeCell ref=\"A1:").append(colName(n)).append("1\"/>")
         .append("<mergeCell ref=\"A2:").append(colName(n)).append("2\"/>")
         .append("</mergeCells>");
        b.append("<pageMargins left=\"0.5\" right=\"0.5\" top=\"0.75\" " +
                 "bottom=\"0.75\" header=\"0.3\" footer=\"0.3\"/>");
        b.append("</worksheet>");
        return b.toString();
    }

    // 生成合并标题行，参数含行列文本样式
    private static String titleRow(int r, int n, String text, int s) {
        return "<row r=\"" + r + "\" ht=\"26\" customHeight=\"1\">" +
               "<c r=\"A" + r + "\" s=\"" + s + "\" t=\"inlineStr\"><is><t>" +
               text + "</t></is></c></row>";
    }

    // 生成单元格XML，参数含引用值样式
    private static String cell(String ref, Object v, int s) {
        if (v instanceof Number) {
            return "<c r=\"" + ref + "\" s=\"" + s + "\"><v>" + v + "</v></c>";
        }
        if (v == null) return "<c r=\"" + ref + "\" s=\"" + s + "\"/>";
        return "<c r=\"" + ref + "\" s=\"" + s + "\" t=\"inlineStr\">" +
               "<is><t xml:space=\"preserve\">" + esc(v.toString()) +
               "</t></is></c>";
    }

    // 生成Word正文XML，m为报表模型
    private static String documentXml(ReportModel m) {
        StringBuilder b = new StringBuilder(XML_HEAD);
        b.append("<w:document xmlns:w=\"").append(NS_W).append("\"><w:body>");
        b.append(para(m.getTitle(), true, true, 32));
        b.append(para(m.getSubtitle(), true, false, 22));
        b.append("<w:tbl><w:tblPr><w:tblW w:w=\"0\" w:type=\"auto\"/><w:tblBorders>")
         .append(tblBorder("top")).append(tblBorder("left"))
         .append(tblBorder("bottom")).append(tblBorder("right"))
         .append(tblBorder("insideH")).append(tblBorder("insideV"))
         .append("</w:tblBorders></w:tblPr><w:tblGrid>");
        for (int i = 0; i < m.getHeaders().length; i++) {
            b.append("<w:gridCol w:w=\"1900\"/>");
        }
        b.append("</w:tblGrid><w:tr><w:trPr><w:tblHeader/></w:trPr>");
        for (String h : m.getHeaders()) b.append(docCell(h, true));
        b.append("</w:tr>");
        for (Object[] row : m.getRows()) {
            b.append("<w:tr>");
            for (int i = 0; i < m.getHeaders().length; i++) {
                Object v = i < row.length ? row[i] : "";
                b.append(docCell(v == null ? "" : v.toString(), false));
            }
            b.append("</w:tr>");
        }
        b.append("</w:tbl><w:p/>");
        for (String note : m.getNotes()) b.append(para(note, false, false, 20));
        b.append("<w:sectPr><w:pgSz w:w=\"16838\" w:h=\"11906\" w:orient=\"landscape\"/>")
         .append("<w:pgMar w:top=\"1080\" w:right=\"720\" w:bottom=\"1080\" w:left=\"720\"/>")
         .append("</w:sectPr></w:body></w:document>");
        return b.toString();
    }

    // 生成Word段落，参数含文本居中加粗字号
    private static String para(String text, boolean center, boolean bold, int sz) {
        return "<w:p><w:pPr><w:jc w:val=\"" + (center ? "center" : "left") +
               "\"/></w:pPr><w:r><w:rPr>" + (bold ? "<w:b/>" : "") +
               "<w:sz w:val=\"" + sz + "\"/><w:rFonts w:eastAsia=\"" + FONT_CN +
               "\"/></w:rPr><w:t xml:space=\"preserve\">" + esc(text) +
               "</w:t></w:r></w:p>";
    }

    // 生成单元格，text文本head表头
    private static String docCell(String text, boolean head) {
        return "<w:tc><w:tcPr>" + (head ? "<w:shd w:val=\"clear\" w:fill=\"DCE6F1\"/>" : "") +
               "</w:tcPr><w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr><w:r>" +
               (head ? "<w:rPr><w:b/></w:rPr>" : "") +
               "<w:t xml:space=\"preserve\">" + esc(text) + "</w:t></w:r></w:p></w:tc>";
    }

    // 生成表格边框，side为边名
    private static String tblBorder(String side) {
        return "<w:" + side + " w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"808080\"/>";
    }

    // 转义XML文本，s为原文
    private static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '&':  b.append("&amp;");  break;
                case '<':  b.append("&lt;");   break;
                case '>':  b.append("&gt;");   break;
                case '"':  b.append("&quot;"); break;
                case '\'': b.append("&apos;"); break;
                default:
                    if (ch >= 0x20 || ch == '\n' || ch == '\t') b.append(ch);
            }
        }
        return b.toString();
    }

    // 列号转字母，n从1起
    private static String colName(int n) {
        StringBuilder s = new StringBuilder();
        while (n > 0) {
            n--;
            s.insert(0, (char) ('A' + n % 26));
            n /= 26;
        }
        return s.toString();
    }

    // 写入ZIP条目，参数含流名文本
    private static void put(ZipOutputStream z, String name, String text) throws Exception {
        z.putNextEntry(new ZipEntry(name));
        z.write(text.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }
}
