package com.ddfplus.util;

import org.junit.Test;

import static org.junit.Assert.*;

public class SymbolTest {
    @Test
    public void testGetSymbolType() {
        assertEquals(SymbolType.Equity_US, Symbol.getSymbolType("AAPL"));
        assertEquals(SymbolType.Rates, Symbol.getSymbolType("USTM3.RT"));
        assertEquals(SymbolType.Platts, Symbol.getSymbolType("AA.PT"));
        assertEquals(SymbolType.Future_Option, Symbol.getSymbolType("CLG3|1300C"));
        assertEquals(SymbolType.Index, Symbol.getSymbolType("$SPX"));
        assertEquals(SymbolType.Baltic, Symbol.getSymbolType("C5TC.BI"));
        assertEquals(SymbolType.YieldBP, Symbol.getSymbolType("ZCYAOH80.BP"));
        assertEquals(SymbolType.Equity_Brazil, Symbol.getSymbolType("VALE3.SA"));
    }

    @Test
    public void testEquity() {
        assertEquals(SymbolType.Equity_US, Symbol.getSymbolType("IBM"));
        assertEquals(SymbolType.Equity_US, Symbol.getSymbolType("-AA"));
        assertEquals(SymbolType.Fund, Symbol.getSymbolType("AAAAX"));
    }

    @Test
    public void testEquityOptionSymbolType() {
        assertEquals(SymbolType.Equity_Option, Symbol.getSymbolType("TSLA|20221014|232.50C"));
        assertEquals(SymbolType.Equity_Option, Symbol.getSymbolType("$SPX|20221014|232.50C"));
        assertEquals(SymbolType.Equity_Option, Symbol.getSymbolType("$SPX|20221014|232.50WC"));
        assertEquals(SymbolType.Equity_Option, Symbol.getSymbolType("$SPX|20221014|232.50WP"));
        assertEquals(SymbolType.Equity_Option, Symbol.getSymbolType("XYZ|20221014|232.50WC"));
        assertEquals(SymbolType.Equity_Option, Symbol.getSymbolType("XYZ|20221014|232.50WP"));
        assertEquals(SymbolType.Equity_Option, Symbol.getSymbolType("$HDX|20221014|232.50PC"));
        assertEquals(SymbolType.Equity_Option, Symbol.getSymbolType("$HDX|20221014|232.50PP"));
    }

    @Test
    public void testFuturesSymbolType() {
        assertEquals(SymbolType.Future, Symbol.getSymbolType("ESM3"));
        assertEquals(SymbolType.Future, Symbol.getSymbolType("ESM33"));
        assertEquals(SymbolType.Future_Option, Symbol.getSymbolType("ESM3|4160C"));
        assertEquals(SymbolType.Future_Option, Symbol.getSymbolType("ZCN3|535C"));
        assertEquals(SymbolType.Future_Option, Symbol.getSymbolType("ZCN23|535C"));
        assertEquals(SymbolType.Future_Option, Symbol.getSymbolType("KFX2600P"));
        assertEquals(SymbolType.Future_Spread, Symbol.getSymbolType("_S_SP_ZCN3_ZCU3"));
    }

    @Test
    public void testFuturesShortSymbol() {
        // March 31
        assertEquals("NGH1", new Symbol("NGH31").getShortSymbol(2021, 8));

        // June 31
        assertEquals("NGM1", new Symbol("NGM31").getShortSymbol(2021, 8));

        // July 31
        assertEquals("NGN1", new Symbol("NGN31").getShortSymbol(2021, 8));

        // August 31
        assertEquals("NGO1", new Symbol("NGQ31").getShortSymbol(2021, 8));

        // Sept 31
        assertEquals("NGP1", new Symbol("NGU31").getShortSymbol(2021, 8));

        // March 41
        assertEquals("NGC1", new Symbol("NGH41").getShortSymbol(2021, 8));

        // June 41
        assertEquals("NGI1", new Symbol("NGM41").getShortSymbol(2021, 8));

        // July 41
        assertEquals("NGL1", new Symbol("NGN41").getShortSymbol(2021, 8));
    }

    @Test
    public void testOptionsShortSymbol() {
        // March 31
        assertEquals("NGC1300C", new Symbol("NGC1300C", 2022, 9).getShortSymbol(2022, 9));
        assertEquals("CLG1300D", new Symbol("CLG1300D", 2022, 9).getShortSymbol(2022, 9));

        assertEquals("CLG1300D", new Symbol("CLG3|1300C", 2022, 9).getShortSymbol(2022, 9));
        assertEquals("CLG1300D", new Symbol("CLG23|1300C", 2022, 9).getShortSymbol(2022, 9));

        // March 31
        assertEquals("NGH1300C", new Symbol("NGH31|1300C", 2021, 8).getShortSymbol(2021, 8));

        assertEquals("NGH1300C", new Symbol("NGH1|1300C", 2021, 8).getShortSymbol(2021, 8));

        // June 31
        assertEquals("NGM1300C", new Symbol("NGM31|1300C", 2021, 8).getShortSymbol(2021, 8));

        // July 31
        assertEquals("NGN1300C", new Symbol("NGN31|1300C", 2021, 8).getShortSymbol(2021, 8));

        // August 31
        assertEquals("NGO1300C", new Symbol("NGQ31|1300C", 2021, 8).getShortSymbol(2021, 8));

        // Sept 31
        assertEquals("NGP1300C", new Symbol("NGU31|1300C", 2021, 8).getShortSymbol(2021, 8));

        // March 41
        assertEquals("NGC1300C", new Symbol("NGH41|1300C", 2021, 8).getShortSymbol(2021, 8));

        // June 41
        assertEquals("NGI1300C", new Symbol("NGM41|1300C", 2021, 8).getShortSymbol(2021, 8));

        // July 41
        assertEquals("NGL1300C", new Symbol("NGN41|1300C", 2021, 8).getShortSymbol(2021, 8));

        assertEquals("CLT1165P", new Symbol("CLZ32|1165P", 2022, 9).getShortSymbol(2022, 9));
        assertEquals("CLT1165P", new Symbol("CLT1165P", 2022, 9).getShortSymbol(2022, 9));

        assertEquals("CLV1025Q", new Symbol("CLV23|1025P", 2022, 9).getShortSymbol(2022, 9));
        assertEquals("CLV1025Q", new Symbol("CLV1025Q", 2022, 9).getShortSymbol(2022, 9));

        assertEquals("MDUV2|3200P", new Symbol("MDUV2|3200P", 2022, 9).getShortSymbol(2022, 9));
        assertEquals("MMCF3|9650C", new Symbol("MMCF3|9650C", 2022, 9).getShortSymbol(2022, 9));
    }

    @Test
    public void testCashShortSymbol() {
        assertEquals("LZYY0", new Symbol("LZYY0").getShortSymbol());
        assertEquals("LZYY0", new Symbol("LZYY00").getShortSymbol());
    }

    @Test
    public void testFutureSpreadShortSymbol() {
        assertEquals("Its already short","_S_SP_ZSN3_ZSX3", new Symbol("_S_SP_ZSN3_ZSX3").getShortSymbol());
        assertEquals("Long -> Short","_S_SP_ZSN3_ZSX3", new Symbol("_S_SP_ZSN23_ZSX23").getShortSymbol());
    }

    @Test
    public void testUDSSymbol() {
        Symbol s = new Symbol("_U_VT_1@ZBZ3|11600C_-1@ZBZ3|11650C");
        assertEquals(SymbolType.Future_Option_UserDefinedSpread,  s.getSymbolType());
        assertEquals("ZB",  s.getCommodityCode());
        assertEquals(2,  s.getSpreadLegs().size());
        assertEquals("ZBZ3|11600C",  s.getSpreadLegs().get(0).getSymbol());
        assertEquals("ZBZ3|11650C",  s.getSpreadLegs().get(1).getSymbol());
    }

    @Test
    public void testIsExpiredFuture() {
        Symbol s = new Symbol("CTZ14");
        assertTrue("2014",s.isExpired());
        s = new Symbol("CTZ34");
        assertFalse(s.isExpired());

        s = new Symbol("CLM25");
        assertTrue("Expired in 2025",s.isExpired());
        s = new Symbol("CLM5");
        assertFalse("Expires in 2035",s.isExpired());
        s = new Symbol("CLM35");
        assertFalse("Expires in 2035",s.isExpired());
    }

    @Test
    public void testIsExpiredFutureSpread() {
        Symbol s = new Symbol("_S_SP_SDN4_SDU5");
        assertFalse(s.isExpired());
        s = new Symbol("_S_SP_SDN14_SDU15");
        assertTrue("2014",s.isExpired());
        s = new Symbol("_S_SP_ZDV4_ZDZ5");
        assertFalse(s.isExpired());
    }

    @Test
    public void testIsExpiredEquityOption() {
        Symbol s = new Symbol("SPY|20240228|423.00C");
        assertFalse(s.isExpired());
        s = new Symbol("SPY   240228C00423000");
        assertFalse(s.isExpired());
    }

    @Test
    public void testFutureOption() {
        Symbol s = new Symbol("CCM670P");
        assertFalse(s.isExpired());
        s = new Symbol("KK7H12");
        assertTrue("2012",s.isExpired());
    }

    @Test
    public void futureParse() {
        Symbol s = new Symbol("ESK5");
        assertEquals(SymbolType.Future,s.getSymbolType());
        assertEquals("ES",s.getCommodityCode());
        assertEquals('K',s.getMonth());
        assertEquals(2035,s.getYear());
        s = new Symbol("ESK25");
        assertEquals(SymbolType.Future,s.getSymbolType());
        assertEquals("ES",s.getCommodityCode());
        assertEquals('K',s.getMonth());
        assertEquals(2025,s.getYear());
    }

    @Test
    public void futureParseFourCharRoot() {
        // 4 char root, 2 digit year
        Symbol s = new Symbol("FJB7Q25");
        assertEquals(SymbolType.Future,s.getSymbolType());
        assertEquals("FJB7",s.getCommodityCode());
        assertEquals('Q',s.getMonth());
        assertEquals(2025,s.getYear());
        // 4 char root, single digit year
        s = new Symbol("FJB7Q5");
        assertEquals(SymbolType.Future,s.getSymbolType());
        assertEquals("FJB7",s.getCommodityCode());
        assertEquals('Q',s.getMonth());
        assertEquals(2035,s.getYear());
    }

    @Test
    public void normalizedSymbol() {
        Symbol s = new Symbol("FJB7Q25");
        assertEquals("2 digit year","FJB7Q25",s.getNormalizedSymbol());
        s = new Symbol("FJB7Q5");
        assertEquals("1 digit year","FJB7Q35",s.getNormalizedSymbol());
    }

    @Test
    public void getShortSymbolForDisplay() {
        // Relative to the same clock Symbol uses, so the test holds on any date
        int year = Symbol._currentYear;
        int month = Symbol._currentMonth;

        // Under 10 years out: regular month code, 1-digit year (e.g. NGZ35 -> NGZ5 in 2026)
        assertEquals("NGZ" + digit(year + 9), Symbol.getShortSymbolForDisplay("NGZ" + yy(year + 9)));

        // 10 years out, this month or later: extended month code (e.g. NGQ36 -> NGO6 in Aug 2026)
        assertEquals("NG" + Symbol.getExtendedFuturesMonthCode(month) + digit(year + 10),
                Symbol.getShortSymbolForDisplay("NG" + Symbol.getFuturesMonthCode(month) + yy(year + 10)));
        assertEquals("NG" + Symbol.getExtendedFuturesMonthCode(12) + digit(year + 10),
                Symbol.getShortSymbolForDisplay("NGZ" + yy(year + 10)));

        if (month > 1) {
            // 10 years out, earlier month: regular code (e.g. NGQ36 -> NGQ6 in Dec 2026)
            char earlier = Symbol.getFuturesMonthCode(month - 1);
            assertEquals("NG" + earlier + digit(year + 10),
                    Symbol.getShortSymbolForDisplay("NG" + earlier + yy(year + 10)));

            // Expired this year: returned unchanged (e.g. NGN26 in Aug 2026)
            String expired = "NG" + earlier + yy(year);
            assertEquals(expired, Symbol.getShortSymbolForDisplay(expired));
        }

        // Expired last year: returned unchanged
        String lastYear = "NGZ" + yy(year - 1);
        assertEquals(lastYear, Symbol.getShortSymbolForDisplay(lastYear));
    }

    private static String yy(int year) {
        return String.format("%02d", year % 100);
    }

    private static char digit(int year) {
        return (char) ('0' + year % 10);
    }



}
