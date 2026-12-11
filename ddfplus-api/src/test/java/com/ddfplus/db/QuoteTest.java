package com.ddfplus.db;

import com.ddfplus.util.DDFDate;
import com.ddfplus.util.XMLNode;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.Assert.*;

public class QuoteTest {

	private Quote quote;

	private SymbolInfo symbolInfo;

	@Before
	public void setUp() throws Exception {
	}


	@Test
	public void testJson() {
		symbolInfo = new SymbolInfo("HGEN", "MEZ900C", "G", '2', null, 1);
		quote = new Quote(symbolInfo);
		// Current Session
		quote.getCombinedSession().setDayCode('1');
		// T Session
		Session t = quote.createSession('1', 'T');
		t.setLast(100);
		String json = quote.toJSONString();
		assertNotNull(json);
		System.out.println(json);
		JSONObject obj = new JSONObject("{" + json + "}");
		JSONObject jsonObject = obj.getJSONObject("HGEN");
		JSONObject t_session = jsonObject.getJSONObject("t_session");
        assertNotNull(t_session);
		assertEquals(100, t_session.getInt("last"));
	}



	@Test
	public void testJsonFractionalQuantities() {
		symbolInfo = new SymbolInfo("TSLA", "TSLA", "NASDAQ", '2', null, 1);
		quote = new Quote(symbolInfo);
		// Current Session
		quote.getCombinedSession().setDayCode('1');
		// Add T session
		Session tSession= quote.createSession('1', 'T');
		// No quantities
		String json = quote.toJSONString();
		assertNotNull(json);
//		System.out.println(json);
		JSONObject obj = new JSONObject("{" + json + "}");
		JSONObject jsonObject = obj.getJSONObject("TSLA");
		assertTrue(jsonObject.isNull("lastsize"));
		assertTrue(jsonObject.isNull("lastsizefractional"));
		assertTrue(jsonObject.isNull("volume"));
		assertTrue(jsonObject.isNull("volumeFractional"));
		// previous
		JSONObject previousSession = jsonObject.getJSONObject("previous_session");
		assertTrue(previousSession.isNull("volume"));
		assertTrue(previousSession.isNull("volumefractional"));
		// t_session
		assertTrue(jsonObject.isNull("t_session"));


		// Add values
		// combined session
		quote.getCombinedSession().setLastSize(11);
		quote.getCombinedSession().setLastSizeFractional(11.123);
		quote.getCombinedSession().setVolume(10);
		quote.getCombinedSession().setVolumeFractional(10.123);
		// previous
		quote.getPreviousSession().setVolume(12);
		quote.getPreviousSession().setVolumeFractional(12.123);

		json = quote.toJSONString();
		assertNotNull(json);
		System.out.println(json);
		obj = new JSONObject("{" + json + "}");
		jsonObject = obj.getJSONObject("TSLA");
		assertEquals(11,jsonObject.getFloat("lastsize"),0.001);
		assertEquals(11.123,jsonObject.getDouble("lastsizefractional"),0.001);
		assertEquals(10,jsonObject.getLong("volume"));
		assertEquals(10.123,jsonObject.getDouble("volumefractional"),0.001);
		//previous
		previousSession = jsonObject.getJSONObject("previous_session");
		assertEquals(12,previousSession.getLong("volume"));
		assertEquals(12.123,previousSession.getDouble("volumefractional"),0.001);

	}

	@Test
	public void toXml() {

		symbolInfo = new SymbolInfo("HGEN", "MEZ900C", "G", '2', null, 1);
		quote = new Quote(symbolInfo);
		// Current Session
		quote.getCombinedSession().setDayCode('1');
		// T Session
		Session t = quote.createSession('1', 'T');
		t.setLast(100);
		String xml = quote.toXMLNode(true).toXMLString();
		assertNotNull(xml);
	}

	@Test
	public void toXML_VN() {
		symbolInfo = new SymbolInfo("RCK.VN", "rck", "TSX-V", 'B', null, 1);
		quote = new Quote(symbolInfo);
		quote.setBid(5.31f);
		quote.setBidSize(1);
		quote.setAsk(5.5f);
		quote.setAskSize(2);
		XMLNode xml = quote.toXMLNode(true);
		assertEquals("5310",xml.getAttribute("bid"));
		assertEquals("100",xml.getAttribute("bidsize"));
		assertEquals("5500",xml.getAttribute("ask"));
		assertEquals("200",xml.getAttribute("asksize"));
	}

	@Test
	public void toJson_VN() {
		symbolInfo = new SymbolInfo("RCK.VN", "rck", "TSX-V", 'B', null, 1);
		quote = new Quote(symbolInfo);
		quote.setBid(5.31f);
		quote.setBidSize(1);
		quote.setAsk(5.5f);
		quote.setAskSize(2);
		String json = quote.toJSONString();
		assertNotNull(json);
		JSONObject obj = new JSONObject("{" + json + "}");
		JSONObject jsonObject = obj.getJSONObject("RCK.VN");
		float bid = jsonObject.getFloat("bid");
		assertEquals(5.310,bid,0.01);
		assertEquals(100,jsonObject.getInt("bidsize"));
		assertEquals(5.50,jsonObject.getFloat("ask"),0.01);
		assertEquals(200,jsonObject.getInt("asksize"));
	}

	@Test
	public void toJson_mode() {
		symbolInfo = new SymbolInfo("ZCZ6", "Corn", "CBOT", '2', null, 1);
		quote = new Quote(symbolInfo);
		quote.getCombinedSession().setDayCode('1');
		quote.getCombinedSession().setLast(440.25f);

		String json = quote.toJSONString(1, true, false, "ZCZ26", "H");
		JSONObject jsonObject = new JSONObject("{" + json + "}").getJSONObject("ZCZ26");
		assertEquals("H", jsonObject.getString("mode"));
		// Right after lastupdate, as in the XML quote
		assertTrue(json, json.matches("(?s).*\"lastupdate\": \\d+, \"mode\": \"H\", \"tzadjustment\".*"));

		// Without a mode the output is as before
		String withoutMode = quote.toJSONString(1, true, false, "ZCZ26");
		assertFalse(withoutMode, withoutMode.contains("\"mode\""));
		assertEquals(withoutMode, quote.toJSONString(1, true, false, "ZCZ26", null));
		assertEquals(json.replace(", \"mode\": \"H\"", ""), withoutMode);
	}

	@Test
	public void cloneTest() {
		symbolInfo = new SymbolInfo("RCK.VN", "rck", "TSX-V", 'B', null, 1);
		quote = new Quote(symbolInfo);
		quote.setBid(5.31f);
		quote.setBidSize(1);
		quote.setAsk(5.5f);
		quote.setAskSize(2);
		ReferenceVolatilityPrice referenceVolatilityPrice = quote.getCombinedSession().getReferenceVolatilityPrice();
		referenceVolatilityPrice.setTradeDate(20260218);
		referenceVolatilityPrice.setVolatility(0.5f);

		Quote c = (Quote) quote.clone();
		assertNotEquals(quote.getCombinedSession().getParentQuote(),c.getCombinedSession().getParentQuote());
		assertNotEquals(referenceVolatilityPrice,c.getCombinedSession().getReferenceVolatilityPrice());
		assertEquals(referenceVolatilityPrice.getTradeDate(),c.getCombinedSession().getReferenceVolatilityPrice().getTradeDate());
		assertEquals(referenceVolatilityPrice.getVolatility(),c.getCombinedSession().getReferenceVolatilityPrice().getVolatility(),0.001);
	}

	// ---- T session (extended hours) display: US equities pre-market, post-market and overnight ----

	private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");
	private static final LocalDate DEC_09 = LocalDate.of(2026, 12, 9);
	private static final LocalDate DEC_10 = LocalDate.of(2026, 12, 10);

	private static Quote equityQuote(LocalDate currentTradeDate) {
		Quote q = new Quote(new SymbolInfo("NVDA", "Nvidia Corp", "NASDAQ", 'A', null, 1));
		q.getCombinedSession().setDayCode(new DDFDate(currentTradeDate.atStartOfDay(Quote.ZONE_ID_CHICAGO)));
		return q;
	}

	// jerq stores NY trade timestamps shifted to the New York wall clock read as Chicago time (adjustTsForTZ)
	private static Session addTSession(Quote q, LocalDate tradeDate, LocalDateTime lastTradeNewYork, float last) {
		Session t = q.createSession(new DDFDate(tradeDate.atStartOfDay(Quote.ZONE_ID_CHICAGO)), 'T');
		t.setLast(last);
		t.setTradeTimestamp(lastTradeNewYork.atZone(Quote.ZONE_ID_CHICAGO).toInstant().toEpochMilli());
		return t;
	}

	private static void setNowNewYork(Quote q, LocalDateTime nowNewYork) {
		q.setClock(Clock.fixed(nowNewYork.atZone(NEW_YORK).toInstant(), Quote.ZONE_ID_CHICAGO));
	}

	private static JSONObject toJson(Quote q) {
		JSONObject obj = new JSONObject("{" + q.toJSONString() + "}");
		return obj.getJSONObject(q.getSymbolInfo().getSymbol());
	}

	@Test
	public void tSession_overnightBeforeRollover_shown() {
		// 9:31pm ET Dec 9: current session still Dec 9, overnight trade belongs to Dec 10
		Quote q = equityQuote(DEC_09);
		addTSession(q, DEC_10, DEC_09.atTime(21, 30), 132.87f);
		setNowNewYork(q, DEC_09.atTime(21, 31));
		JSONObject json = toJson(q);
		assertFalse(json.isNull("t_session"));
		assertEquals(132.87, json.getJSONObject("t_session").getDouble("last"), 0.001);
	}

	@Test
	public void tSession_overnightAfterRollover_shown() {
		// 9:31pm ET Dec 9, current session already rolled to Dec 10 (this was hidden before the fix)
		Quote q = equityQuote(DEC_10);
		addTSession(q, DEC_10, DEC_09.atTime(21, 30), 132.87f);
		setNowNewYork(q, DEC_09.atTime(21, 31));
		assertFalse(toJson(q).isNull("t_session"));
	}

	@Test
	public void tSession_overnightAfterMidnight_shown() {
		Quote q = equityQuote(DEC_10);
		addTSession(q, DEC_10, DEC_10.atTime(1, 30), 132.87f);
		setNowNewYork(q, DEC_10.atTime(1, 31));
		assertFalse(toJson(q).isNull("t_session"));
	}

	@Test
	public void tSession_preMarket_shown() {
		Quote q = equityQuote(DEC_10);
		addTSession(q, DEC_10, DEC_10.atTime(7, 0), 132.87f);
		setNowNewYork(q, DEC_10.atTime(7, 1));
		assertFalse(toJson(q).isNull("t_session"));
	}

	@Test
	public void tSession_regularHours_preMarketLastShown() {
		Quote q = equityQuote(DEC_10);
		addTSession(q, DEC_10, DEC_10.atTime(9, 20), 132.87f);
		setNowNewYork(q, DEC_10.atTime(14, 0));
		assertFalse(toJson(q).isNull("t_session"));
	}

	@Test
	public void tSession_afterClose_stalePreMarketLastHidden() {
		Quote q = equityQuote(DEC_10);
		addTSession(q, DEC_10, DEC_10.atTime(9, 20), 132.87f);
		setNowNewYork(q, DEC_10.atTime(16, 30));
		assertTrue(toJson(q).isNull("t_session"));
	}

	@Test
	public void tSession_postMarket_shown() {
		Quote q = equityQuote(DEC_10);
		addTSession(q, DEC_10, DEC_10.atTime(17, 30), 133.10f);
		setNowNewYork(q, DEC_10.atTime(17, 31));
		assertFalse(toJson(q).isNull("t_session"));
	}

	@Test
	public void tSession_afterClose_overnightOnlyLastHidden() {
		// Illiquid stock: its only T trade was overnight, 11pm ET the evening before the trade date
		Quote q = equityQuote(DEC_10);
		addTSession(q, DEC_10, DEC_09.atTime(23, 0), 132.87f);
		setNowNewYork(q, DEC_10.atTime(16, 30));
		assertTrue(toJson(q).isNull("t_session"));
	}

	@Test
	public void tSession_newerTradeDateWins() {
		// Current session Dec 9 has its post-market T session; overnight trading for Dec 10 has started
		Quote q = equityQuote(DEC_09);
		addTSession(q, DEC_09, DEC_09.atTime(17, 30), 131.00f);
		addTSession(q, DEC_10, DEC_09.atTime(21, 30), 132.87f);
		setNowNewYork(q, DEC_09.atTime(21, 31));
		assertEquals(132.87, toJson(q).getJSONObject("t_session").getDouble("last"), 0.001);
	}

	@Test
	public void tSession_olderTradeDateWithSameDayCodeIgnored() {
		// Nov 10 and Dec 10 share day code '0'; a month-old T session must not be shown
		Quote q = equityQuote(DEC_10);
		addTSession(q, LocalDate.of(2026, 11, 10), LocalDateTime.of(2026, 11, 10, 17, 30), 120.00f);
		setNowNewYork(q, DEC_10.atTime(10, 0));
		assertTrue(toJson(q).isNull("t_session"));
		assertNull(q.getTSession(q.getCombinedSession()));
	}

	@Test
	public void tSession_noTSession_unaffected() {
		// Non-equity markets have no T session: no t_session, last_t null
		Quote q = new Quote(new SymbolInfo("ZCH27", "Corn", "CBOT", '2', null, 1));
		q.getCombinedSession().setDayCode(new DDFDate(DEC_10.atStartOfDay(Quote.ZONE_ID_CHICAGO)));
		setNowNewYork(q, DEC_10.atTime(21, 30));
		JSONObject json = toJson(q);
		assertTrue(json.isNull("t_session"));
		assertTrue(json.isNull("last_t"));
	}

}
