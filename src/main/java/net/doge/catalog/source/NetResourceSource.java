package net.doge.catalog.source;

import net.doge.i18n.I18n;

/**
 * @author Doge
 * @description 源
 * @date 2020/12/7
 */
public class NetResourceSource {
    public static final String[] NAMES = I18n.options(() -> new String[]{
            I18n.getText("source.NC"),
            I18n.getText("source.KG"),
            I18n.getText("source.QQ"),
            I18n.getText("source.KW"),
            I18n.getText("source.MG"),
            I18n.getText("source.XM"),
            I18n.getText("source.QI"),
            I18n.getText("source.ME"),
            I18n.getText("source.HK"),
            I18n.getText("source.DB"),
            I18n.getText("source.DT"),
            I18n.getText("source.BI"),
            I18n.getText("source.HF"),
            I18n.getText("source.GG"),
            I18n.getText("source.FS"),
            I18n.getText("source.YY"),
            I18n.getText("source.FA"),
            I18n.getText("source.LZ"),
            I18n.getText("source.QS"),
            I18n.getText("source.all")
    });

    public static final int NC = 0;
    public static final int KG = 1;
    public static final int QQ = 2;
    public static final int KW = 3;
    public static final int MG = 4;
    public static final int XM = 5;
    public static final int QI = 6;
    public static final int ME = 7;
    public static final int HK = 8;
    public static final int DB = 9;
    public static final int DT = 10;
    public static final int BI = 11;
    public static final int HF = 12;
    public static final int GG = 13;
    public static final int FS = 14;
    public static final int YY = 15;
    public static final int FA = 16;
    public static final int LZ = 17;
    public static final int QS = 18;

    public static final int ALL = 19;
}
