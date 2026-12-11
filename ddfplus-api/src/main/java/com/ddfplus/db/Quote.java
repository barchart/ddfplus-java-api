/**
 * Copyright (C) 2004 - 2015 by Barchart.com, Inc. All Rights Reserved.
 * <p>
 * This software is the proprietary information of Barchart.com, Inc.
 * Use is subject to license terms.
 */

package com.ddfplus.db;

import com.ddfplus.enums.MarketConditionType;
import com.ddfplus.messages.DdfMarketBase;
import com.ddfplus.util.DDFDate;
import com.ddfplus.util.ParserHelper;
import com.ddfplus.util.Symbol;
import com.ddfplus.util.XMLNode;

import java.io.Serializable;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The Quote class encapsulates the complete quotation information for a given
 * Symbol. It contains Session objects which have the data. The Quote object
 * also contains formatting and other information.
 */
public class Quote implements Cloneable, Serializable {



    public enum CacheAge {SevenDays, SixWeeks, SixWeeksPlus}

    public static final ZoneId ZONE_ID_CHICAGO = ZoneId.of("America/Chicago");
    // By defining the serialVersionUID we can keep Object Serialization
    // consistent.
    private static final long serialVersionUID = 9094149815858170620L;
    private static final char BASECODE_DECIMALS_TWO = 'B';

    private Clock clock = Clock.system(ZONE_ID_CHICAGO);
    private volatile String _ddfExchange = "";
    private final SymbolInfo _symbolInfo;
    // Request symbol can be short symbol
    private String _requestSymbol = null;
    // Prices
    private volatile float _ask = 0.0f;
    private volatile int _askSize = 0;
    private volatile float _bid = 0.0f;
    private volatile int _bidSize = 0;
    // BOLO fields
    private float _bolbid;
    private int _bolbidsize;
    private float _bolask;
    private int _bolasksize;

    // Sessions
    protected volatile Session _combinedSession = new Session(this);
    protected volatile Session _previousSession = new Session(this);
    protected volatile Session _zSession = null;
    private final List<Session> _sessions = new CopyOnWriteArrayList<Session>();

    private volatile char _flag = '\0';
    private volatile MarketConditionType _marketCondition = MarketConditionType.NORMAL;
    protected volatile long _lastUpdated = 0;

    // Original DDF Message
    private volatile DdfMarketBase _message = null;
    private volatile char _permission = '\0';
    // Openfeed Fields
    private long _seqNo;
    private long _marketId;
    private long _cacheTimeMs;
    private CacheAge _cacheAge;


    public Quote(SymbolInfo symbolInfo) {
        this._symbolInfo = symbolInfo;
    }

    /**
     * Clones the Quote object. This creates a copy of the Quote object (as
     * opposed to just a pointer reference. Useful if you implementing delay
     * queues, or anything that requires a second physical copy of the Quote.
     */
    @Override
    public Object clone() {

        Quote q = new Quote(_symbolInfo);

        q._ask = _ask;
        q._askSize = _askSize;
        q._bid = _bid;
        q._bidSize = _bidSize;
        // Bolo
        q._bolbid = _bolbid;
        q._bolbidsize = _bolbidsize;
        q._bolask = _bolask;
        q._bolasksize = _bolasksize;
        q._ddfExchange = _ddfExchange;
        q._flag = _flag;
        q._lastUpdated = this._lastUpdated;
        q._marketCondition = _marketCondition;

        q._message = _message;
        q._permission = _permission;

        q._combinedSession = (Session) _combinedSession.clone(q);
        q._previousSession = (Session) _previousSession.clone(q);
        if (_zSession != null) {
            q._zSession = (Session) _zSession.clone(q);
        }

        q._sessions.addAll(_sessions);
        q._requestSymbol = _requestSymbol;
        q._seqNo = _seqNo;
        q._marketId = _marketId;
        q._cacheTimeMs = _cacheTimeMs;
        q._cacheAge = _cacheAge;

        return q;

    }

    /**
     * Creates a session given a specific day and session code, stores it, and
     * returns it. Only creates the session if necessary otherwise returns the
     * current session.
     *
     * @param dayCode     Day Code
     * @param sessionCode Session Code
     * @return Session Current session object.
     */
    public Session createSession(char dayCode, char sessionCode) {
        Session session = this.getSession(dayCode, sessionCode);
        if (session == null) {
            session = new Session(this, DDFDate.fromDayCode(dayCode), sessionCode);

            if ((sessionCode == 'R') || (sessionCode == 'T'))
                _sessions.add(session);
        }

        return session;
    }

    /**
     * Creates a session given a specific day and session code, stores it, and
     * returns it. Only creates the session if necessary otherwise returns the
     * current session.
     *
     * @param date        date
     * @param sessionCode Session Code
     * @return Session Current session object.
     */
    public Session createSession(DDFDate date, char sessionCode) {
        char dayCode = date.getDayCode();

        Session session = this.getSession(dayCode, sessionCode);
        if (session == null) {
            session = new Session(this, date, sessionCode);

            if ((sessionCode == 'R') || (sessionCode == 'T'))
                _sessions.add(session);
        }

        return session;
    }

    /**
     * Returns the best Ask (offer) price.
     *
     * @return <code>float</code> The Ask price
     */

    public float getAsk() {
        return _ask;
    }

    /**
     * Returns the size of the best Ask (Offer).
     *
     * @return <code>int</code> The Ask size
     */

    public int getAskSize() {
        return _askSize;
    }

    /**
     * Returns the best bid price.
     *
     * @return The Bid price
     */
    public float getBid() {
        return _bid;
    }

    /**
     * Returns the size of the best bid.
     *
     * @return <code>int</code> The bid size
     */

    public int getBidSize() {
        return _bidSize;
    }

    public float getBolbid() {
        return _bolbid;
    }

    public void setBolbid(float _bolbid) {
        this._bolbid = _bolbid;
    }

    public int getBolbidsize() {
        return _bolbidsize;
    }

    public void setBolbidsize(int _bolbidsize) {
        this._bolbidsize = _bolbidsize;
    }

    public float getBolask() {
        return _bolask;
    }

    public void setBolask(float _bolask) {
        this._bolask = _bolask;
    }

    public int getBolasksize() {
        return _bolasksize;
    }

    public void setBolasksize(int _bolasksize) {
        this._bolasksize = _bolasksize;
    }

    public void clearBolo() {
        this._bolbid = this._bolask = this._bolasksize = this._bolbidsize = 0;
    }

    /**
     * Returns the change, i.e. the difference between the last price and the
     * previous day's last (or settling) price.
     *
     * @return <code>float</code> The change
     */

    public float getChange() {
        float last = this._combinedSession.getLast();
        if (last == 0.0f)
            return 0.0f;

        float prev = _previousSession.getLast();
        if (prev == 0.0f)
            return 0.0f;

        return last - prev;
    }

    /**
     * Returns the combined trading session for the Quote. The combined session
     * is the standard session used, and includes both electronic and pit
     * session, if applicable. For equities, there is only one session.
     *
     * @return <code>Session</code> The combined session object.
     */

    public Session getCombinedSession() {
        return _combinedSession;
    }

    /**
     * Returns the ddf exchange code that the Quote is on.
     *
     * @return <code>String</code> - The ddf exchange code.
     */

    public String getDDFExchange() {
        return _ddfExchange;
    }


    /**
     * Returns the flag (if any) associated with the quote. Flags could be 'c'
     * for close, 's' for settle.
     *
     * @return <code>char</code> - the flag
     */
    public char getFlag() {
        return _flag;
    }

    /**
     * Last time the Quote was updated in ms.
     *
     * @return update time in ms.
     */
    public long getLastUpdated() {
        return _lastUpdated;
    }

    /**
     * Gets the Market Condition for the symbol.
     *
     * @return Market Condition
     */

    public MarketConditionType getMarketCondition() {
        return _marketCondition;
    }


    /**
     * Returns the last Message object that influenced this Quote.
     *
     * @return <code>Message</code> The original Message object
     */

    public DdfMarketBase getMessage() {
        return _message;
    }

    /**
     * Return the permission of the quote. One of 'R', 'S', 'I'.
     *
     * @return <code>char</code> The mode/permission of the quote.
     */

    public char getPermission() {
        return _permission;
    }

    /**
     * Returns the previous trading session for the Quote. The previous session
     * is used to calculate changes, and to see the data for "yesterday."
     *
     * @return <code>Session</code> The previous session object.
     */

    public Session getPreviousSession() {
        return _previousSession;
    }

    /**
     * Returns the 'Z' trading session for the Quote. The Z session includes
     * all trades, even the ones that do not update Last.
     *
     * @return <code>Session</code> The 'Z' session object.
     */
    public Session getZSession() {
        return _zSession;
    }

    /**
     * Returns the 'Z' trading session for the Quote. The Z session includes
     * all trades, even the ones that do not update Last.
     *
     * @return <code>Session</code> The 'Z' session object.
     */
    public Session createZSession() {
        if (_zSession == null) {
            _zSession = new Session(this);
        }
        return _zSession;
    }

    /**
     * Returns the specific session for a day and session.
     *
     * @param dayCode     Day Code
     * @param sessionCode Session Code
     * @return Session
     */

    public Session getSession(char dayCode, char sessionCode) {
        for (Session session : _sessions) {
            if ((session.getDayCode() == dayCode) && (session.getSessionCode() == sessionCode))
                return session;
        }

        return null;
    }

    /**
     * Returns the 'T' (extended hours) session to show alongside the given current session: the T session with the
     * newest trade date on or after the current session's trade date.
     * <p>
     * A T session can be for a later trade date than the current session: US equities overnight trading (9pm-4am ET)
     * belongs to the next trade date and starts before the current session rolls over. Dates are compared, not day
     * codes, because day codes repeat every month.
     *
     * @param current Current session, normally the combined session.
     * @return The T session, or null if there is none.
     */
    public Session getTSession(Session current) {
        if (current == null) {
            return null;
        }
        if (current.getDay() == null) {
            // No date to compare, fall back to the day code
            return getSession(current.getDayCode(), 'T');
        }
        LocalDate currentDate = current.getDay().getDate().toLocalDate();
        Session result = null;
        LocalDate resultDate = null;
        for (Session session : _sessions) {
            if (session.getSessionCode() != 'T' || session.getDay() == null) {
                continue;
            }
            LocalDate date = session.getDay().getDate().toLocalDate();
            if (!date.isBefore(currentDate) && (resultDate == null || date.isAfter(resultDate))) {
                result = session;
                resultDate = date;
            }
        }
        return result;
    }

    // For testing
    void setClock(Clock clock) {
        this.clock = clock;
    }

    /**
     * Returns the symbol of the Quote object, e.g. IBM or ZNZ7
     *
     * @return <B>String</B> The symbol
     */

    public SymbolInfo getSymbolInfo() {
        return _symbolInfo;
    }

    public void setAsk(float value) {
        _ask = value;
    }

    public void setAskSize(int value) {
        _askSize = value;
    }

    public void setBid(float value) {
        _bid = value;
    }

    public void setBidSize(int value) {
        _bidSize = value;
    }


    /**
     * Sets the flag.
     *
     * @param value <code>char</code> The flag
     */

    public void setFlag(char value) {
        _flag = value;
    }


    public void setCombinedSession(Session session) {
        _combinedSession = session;
    }


    /**
     * Sets the Market Condition for the symbol.
     *
     * @param value <code>char</code> The Market Condition
     */

    public void setMarketCondition(MarketConditionType value) {
        _marketCondition = value;
    }

    /**
     * Sets the Message object to the quote. This allows the user app to pull
     * extra data and read deeper into the quote.
     *
     * @param message <code>Message</code> The Message object
     */

    protected void setMessage(DdfMarketBase message) {
        _message = message;
        if (_ddfExchange.length() < 1)
            _ddfExchange = "" + _message.getExchange();
    }


    /**
     * Sets the ddf exchange code.
     *
     * @param value <code>String</code> The ddf exchange
     */

    public void setDDFExchange(String value) {
        _ddfExchange = value;
    }


    public void setPermission(char c) {
        _permission = c;
    }


    public void setPreviousSession(Session session) {
        _previousSession = session;
    }

    /**
     * Last Updated in UTC, because this is used by PHP quote systems to compare
     * against db data, to determine which is fresher.
     */

    public void updateLastUpdated() {
        _lastUpdated = System.currentTimeMillis();
    }


    public void updateLastUpdated(long millis) {
        _lastUpdated = millis;
    }

    public String toJSONString() {
        return toJSONString(0, true, false);
    }

    public String toJSONString(int version, boolean displayBbo, boolean useEquityExtendedDecimals) {
        return toJSONString(version, displayBbo, useEquityExtendedDecimals, null);
    }

    private boolean isUseFractional(String exchange) {
        switch (exchange) {
            case "NYSE":
            case "AMEX":
            case "NASDAQ":
            case "CRYPTO":
                return true;
            default:
                return false;
        }
    }

    private boolean isEquity(String exchange) {
        switch (exchange) {
            case "NYSE":
            case "AMEX":
            case "NASDAQ":
                return true;
            default:
                return false;
        }
    }

    public String toJSONString(int version, boolean displayBbo, boolean useEquityExtendedDecimals, String displaySymbol) {
        return toJSONString(version, displayBbo, useEquityExtendedDecimals, displaySymbol, null);
    }

    /**
     * @param mode the quote's data mode (e.g. R realtime, I delayed, D end of day), written as "mode" after
     *             "lastupdate" as in the XML quote. Left out when null.
     */
    public String toJSONString(int version, boolean displayBbo, boolean useEquityExtendedDecimals, String displaySymbol, String mode) {
        char baseCode = this._symbolInfo.getBaseCode();
        boolean opra = this._symbolInfo.getExchange().equals("OPRA");
        // US Exchange Equity
        boolean multiply100 = false;
        boolean useFractional = isUseFractional(this._symbolInfo.getExchange());
        boolean isEquity = isEquity(this._symbolInfo.getExchange());
        if (useEquityExtendedDecimals) {
            String exchange = this._symbolInfo.getExchange();
            switch (exchange) {
                case "NYSE":
                case "NASDAQ":
                case "AMEX":
                case "OTC":
                    baseCode = 'C';
                    break;
                case "TSX":
                case "TSXV":
                case "TSX-V":
                    baseCode = 'B';
                    multiply100 = true;
                    break;
            }
        } else {
            // TSX, Venture
            switch (this._symbolInfo.getExchange()) {
                case "TSX":
                case "TSXV":
                case "TSX-V":
                    multiply100 = true;
                    break;
            }
        }

        Session session = this._combinedSession;
        Session session_t = this.getTSession(this._combinedSession);

        boolean useZSessionAsCurrentSession = isZSessionNewerThanCurrentSession();
        boolean useZSessionForCurrentSession = isZSessionForCurrentSession();
        Session previousSession = this._previousSession;

        if (useZSessionAsCurrentSession) {
            session = _zSession;
            previousSession = _combinedSession;
            session_t = this.getTSession(this._zSession);
        }

        String symbol = this._symbolInfo.getSymbol();
        String keySymbol = symbol;
        if (displaySymbol != null) {
            keySymbol = displaySymbol;
        }
        StringBuilder sb = new StringBuilder("\"" + keySymbol + "\": { " + "\"symbol\": \""
                + symbol + "\""
                + (this._symbolInfo.getLongSymbol() != null ? (", \"longsymbol\": \"" + this._symbolInfo.getLongSymbol() + "\"") : "")
                + ", \"name\": \""
                + this._symbolInfo.getName().replaceAll("\"", "\\\\\"") + "\"" + ", \"exchange\": \""
                + this._symbolInfo.getExchange() + "\"" + ", \"basecode\": \"" + this._symbolInfo.getBaseCode() + "\""
                + ", \"pointvalue\": " + this._symbolInfo.getPointValue() + ", \"tickincrement\": "
                + this._symbolInfo.getTickIncrement() + ", \"ddfexchange\": "
                + (((this._ddfExchange == null) || (this._ddfExchange.length() == 0)) ? "null"
                : "\"" + this._ddfExchange + "\"")
        );

        if (session.getDay() != null) {
            sb.append(
                    ", \"day\": \"" + session.getDayCode() + "\", ");
            String dt = LocalDate.from(session.getDay().getDate()).format(DateTimeFormatter.ISO_DATE);
            sb.append("\"date\": \"" + dt + "\"");
        }

        if (!useZSessionAsCurrentSession) {
            sb.append(", \"flag\": " + ((this._flag != '\0') ? ("\"" + this._flag + "\"") : "null"));
        } else {
            sb.append(", \"flag\": \"p\"");
        }

        sb.append(", \"lastupdate\": " + (new DDFDate(_lastUpdated).toDDFString()));
        if (mode != null) {
            sb.append(", \"mode\": \"" + mode + "\"");
        }
        sb.append(", \"tzadjustment\": " + session.getTzAdjustment());

        if (displayBbo && !useZSessionAsCurrentSession) {
            String bidSize = (_bidSize == ParserHelper.DDFAPI_NOVALUE) ? "null" : (multiply100 ? Integer.toString(_bidSize * 100) :  Integer.toString(_bidSize));
            String askSize = (_askSize == ParserHelper.DDFAPI_NOVALUE) ? "null" : (multiply100 ? Integer.toString(_askSize * 100) : Integer.toString(_askSize));
            sb.append(
                    ", \"bid\": "
                            + ((_bid == ParserHelper.DDFAPI_NOVALUE) ? "null"
                            : ParserHelper.float2string(_bid, baseCode, ParserHelper.PURE_DECIMAL))
                            + ", \"bidsize\": " + bidSize
                            + ", \"ask\": " + ((_ask == ParserHelper.DDFAPI_NOVALUE) ? "null"
                            : ParserHelper.float2string(_ask, baseCode, ParserHelper.PURE_DECIMAL))
                            + ", \"asksize\": " + askSize);
            if (opra && _ask != ParserHelper.DDFAPI_NOVALUE) {
                float midpoint = calcMidPoint();
                sb.append(", \"midpoint\": " + ParserHelper.float2string(midpoint, 'C', ParserHelper.PURE_DECIMAL));
            }
            if (session.getOfficialBestBidOffer() != null) {
                buildJsonOfficialBestBidOffer(session, baseCode, sb);
            }
            if(isEquity) {
                // Bolo Fields
                buildJsonBoloFields(sb,baseCode);
            }
        }

        Float voloi = null;
        if (opra && session.getVolume() != ParserHelper.DDFAPI_NOVALUE && session.getOpenInterest() != ParserHelper.DDFAPI_NOVALUE) {
            voloi = calcVolOi(session);
        }
        if (!useZSessionAsCurrentSession) {
            sb.append(", " + "\"open\": "
                    + ((session.getOpen() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getOpen(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"high\": "
                    + ((session.getHigh() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getHigh(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"low\": "
                    + ((session.getLow() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getLow(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"last\": "
                    + ((session.getLast() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getLast(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"last2\": "
                    + ((session.getLast(1) == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getLast(1), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"last3\": "
                    + ((session.getLast(2) == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getLast(2), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"last_t\": "
                    + (((session_t != null) && (session_t.getLast() != ParserHelper.DDFAPI_NOVALUE)) ? ParserHelper.float2string(session_t.getLast(), baseCode, ParserHelper.PURE_DECIMAL) : "null")
                    + ", \"lastsize\": " + session.getLastSizeDisplay(multiply100)
                    + (useFractional ? ", \"lastsizefractional\": " + ((session.getLastSizeFractional() == ParserHelper.DDFAPI_NOVALUE) ? "null" : (multiply100 ?  session.getLastSizeFractional() * 100 : Double.toString(session.getLastSizeFractional()) )) : "")
                    + ", \"lasttrade\": " + ((session.getLastTrade() == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(session.getLastTrade(), baseCode,ParserHelper.PURE_DECIMAL))
                    + ", \"tradetimestamp\": " + session.getTradeTimestamp() +
                    ", \"settlement\": " + ((session.getSettlement() == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(session.getSettlement(), baseCode,ParserHelper.PURE_DECIMAL))
                    + ", \"previous\": "
                    + ((session.getPrevious() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getPrevious(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"previousdate\": "
                    + ((session.getPreviousDay() == null) ? "null"
                    : "\"" + session.getPreviousDay().toYYYYMMDDString() + "\"")
                    + ", \"volume\": "
                    + ((session.getVolume() == ParserHelper.DDFAPI_NOVALUE) ? "null" : session.getVolume())
                    + (useFractional ? ", \"volumefractional\": " + ((session.getVolumeFractional() == ParserHelper.DDFAPI_NOVALUE) ? "null" : Double.toString(session.getVolumeFractional())) : "")
                    + ", \"openinterest\": "
                    + ((session.getOpenInterest() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : session.getOpenInterest())
                    + ", \"openinterestdate\": "
                    + ((session.getOpenInterestDate() == null) ? "null"
                    : "\"" + session.getOpenInterestDate().toYYYYMMDDString() + "\"")
                    + (voloi != null ? ", \"voloi\": " + voloi : "")
                    + ", \"numtrades\": " + session.getNumberOfTrades() + ", \"pricevolume\": " + ParserHelper.float2string(session.getPriceVolume(), 'A', ParserHelper.PURE_DECIMAL, false)
                    + ", \"timestamp\": " + session.getTimeInMillis()
                    + (useZSessionForCurrentSession ? (
                    ", \"last_z\": "
                            + ((_zSession.getLast() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                            : ParserHelper.float2string(_zSession.getLast(), baseCode,
                            ParserHelper.PURE_DECIMAL))
                            + ", \"lastsize_z\": " + _zSession.getLastSizeDisplay(multiply100)
                            + (useFractional ? ", \"lastsizefractional_z\": " + ((_zSession.getLastSizeFractional() == ParserHelper.DDFAPI_NOVALUE) ? "null" : (multiply100 ? _zSession.getLastSizeFractional() * 100: Double.toString(_zSession.getLastSizeFractional()))) : "")
                            + ", \"tradetimestamp_z\": " + _zSession.getTradeTimestamp()) : "")
                    + ", \"seqno\": " + _seqNo
                    + ", \"marketId\": " + _marketId
            );
        } else {
            sb.append(", " + "\"open\": "
                    + ((session.getOpen() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getOpen(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"high\": "
                    + ((session.getHigh() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getHigh(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"low\": "
                    + ((session.getLow() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getLow(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"last_z\": "
                    + ((session.getLast() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getLast(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"last\": null"
                    + ", \"last2\": null"
                    + ", \"last3\": null"
                    + ", \"last_t\": "
                    + (((session_t != null) && (session_t.getLast() != ParserHelper.DDFAPI_NOVALUE)) ? ParserHelper
                    .float2string(session_t.getLast(), baseCode, ParserHelper.PURE_DECIMAL)
                    : "null")
                    + ", \"lastsize\": null"
                    + ", \"lasttrade\": " + ((session.getLastTrade() == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(session.getLastTrade(), baseCode,ParserHelper.PURE_DECIMAL))
                    + ", \"lastsize_z\": " + session.getLastSizeDisplay(multiply100)
                    + (useFractional ? ", \"lastsizefractional_z\": " + ((session.getLastSizeFractional() == ParserHelper.DDFAPI_NOVALUE) ? "null" : (multiply100 ? session.getLastSizeFractional() * 100: Double.toString(session.getLastSizeFractional()))) : "")
                    + ", \"tradetimestamp\": null"
                    + ", \"tradetimestamp_z\": " + session.getTradeTimestamp()
                    + ", \"settlement\": "
                    + ((session.getSettlement() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(session.getSettlement(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"previous\": "
                    + ((_combinedSession.getSettlement() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : ParserHelper.float2string(_combinedSession.getSettlement(), baseCode,
                    ParserHelper.PURE_DECIMAL))
                    + ", \"volume\": "
                    + ((session.getVolume() == ParserHelper.DDFAPI_NOVALUE) ? "null" : session.getVolume())
                    + (useFractional ? ", \"volumefractional\": " + ((session.getVolumeFractional() == ParserHelper.DDFAPI_NOVALUE) ? "null" : Double.toString(session.getVolumeFractional())) : "")
                    + ", \"openinterest\": "
                    + ((session.getOpenInterest() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                    : session.getOpenInterest())
                    + ", \"openinterestdate\": "
                    + ((session.getOpenInterestDate() == null) ? "null"
                    : "\"" + session.getOpenInterestDate().toYYYYMMDDString() + "\"")
                    + ", \"numtrades\": " + session.getNumberOfTrades() + ", \"pricevolume\": " + ParserHelper.float2string(session.getPriceVolume(), 'A', ParserHelper.PURE_DECIMAL, false)
                    + ", \"timestamp\": " + session.getTimeInMillis()
                    + ", \"seqno\": " + _seqNo
                    + ", \"marketId\": " + _marketId
            );
        }
        //
        buildJsonReferenceVolatilityPrice(session, baseCode, sb);
        buildJsonPriceLimits(session, baseCode, sb);
        buildJsonMarketOpenInterest(session, sb);
        buildJsonVwap(session, baseCode, sb);

        if ((session_t != null) && (session_t.getLast() != ParserHelper.DDFAPI_NOVALUE)) {
            boolean display = true;
            if (session_t.getTradeTimestamp() != 0) {
                // Trade timestamps are stored shifted to the exchange's wall clock (jerq adjusts NY instruments +1h),
                // so reading them in Chicago gives the exchange local time.
                ZonedDateTime tradeTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(session_t.getTradeTimestamp()), ZONE_ID_CHICAGO);
                ZonedDateTime now = ZonedDateTime.now(clock);
                LocalDate tSessionDate = session_t.getDay() != null ? session_t.getDay().getDate().toLocalDate() : null;
                if (tSessionDate != null && now.toLocalDate().equals(tSessionDate) && now.getHour() >= 15) {
                    // After the close of the T session's trade date: only show post-market trades of that trade date.
                    // Hides a pre-market last, and an overnight last from the evening before the trade date.
                    display = tradeTime.toLocalDate().equals(tSessionDate) && tradeTime.getHour() >= 12;
                }
                // Otherwise show it: pre-market and regular hours, and overnight trading for the next trade date,
                // which starts the evening before that date.
            }
            if (display) {
                sb.append(", \"t_session\" : { ");
                sb.append("\"last\": " + ParserHelper.float2string(session_t.getLast(), baseCode, ParserHelper.PURE_DECIMAL));
                sb.append(", \"lastsize\": " + session_t.getLastSizeDisplay(multiply100));
                if(useFractional) {
                    sb.append(", \"lastsizefractional\": " + ((session_t.getLastSizeFractional() == ParserHelper.DDFAPI_NOVALUE) ? "null" : (multiply100 ? session_t.getLastSizeFractional() * 100 : Double.toString(session_t.getLastSizeFractional()))));
                }
                sb.append(", \"tradetimestamp\": " + (session_t.getTradeTimestamp() == 0 ? null : session_t.getTradeTimestamp()));
                sb.append(", \"timestamp\": " + (session_t.getTimeInMillis() == 0 ? null : session_t.getTimeInMillis()));
                if (session_t.getNumberOfTrades() != 0) {
                    sb.append(", \"numtrades\": " + session_t.getNumberOfTrades());
                }
                if (session_t.getVolume() != ParserHelper.DDFAPI_NOVALUE) {
                    sb.append(", \"volume\": " + session_t.getVolume());
                }
                if (useFractional && session_t.getVolumeFractional() != ParserHelper.DDFAPI_NOVALUE) {
                    sb.append(", \"volumefractional\": " + session_t.getVolumeFractional());
                }
                if (session_t.getPriceVolume() != ParserHelper.DDFAPI_NOVALUE) {
                    sb.append(", \"pricevolume\": " + ParserHelper.float2string(session_t.getPriceVolume(), 'A', ParserHelper.PURE_DECIMAL, false));
                }

                sb.append("}");
            }
        }

        sb.append(", " + "\"previous_session\": { ");
        sb.append("\"last\": " + ((previousSession.getLast() == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(previousSession.getLast(), baseCode, ParserHelper.PURE_DECIMAL)));
        sb.append(((previousSession.getOpen() == ParserHelper.DDFAPI_NOVALUE) ? "" : ",\"open\": " + ParserHelper.float2string(previousSession.getOpen(), baseCode, ParserHelper.PURE_DECIMAL)));
        sb.append(((previousSession.getHigh() == ParserHelper.DDFAPI_NOVALUE) ? "" : ",\"high\": " + ParserHelper.float2string(previousSession.getHigh(), baseCode, ParserHelper.PURE_DECIMAL)));
        sb.append(((previousSession.getLow() == ParserHelper.DDFAPI_NOVALUE) ? "" : ",\"low\": " + ParserHelper.float2string(previousSession.getLow(), baseCode, ParserHelper.PURE_DECIMAL)));
        sb.append(((previousSession.getPrevious() == ParserHelper.DDFAPI_NOVALUE) ? "" : ",\"previous\": " + ParserHelper.float2string(previousSession.getPrevious(), baseCode, ParserHelper.PURE_DECIMAL)));
        sb.append(((previousSession.getPreviousDay() == null) ? "" : ",\"previousdate\": " + "\"" + previousSession.getPreviousDay().toYYYYMMDDString() + "\""));
        sb.append((previousSession.getVolume() == ParserHelper.DDFAPI_NOVALUE) ? "" : ",\"volume\": " + previousSession.getVolume());
        if(useFractional) {
            sb.append((previousSession.getVolumeFractional() == ParserHelper.DDFAPI_NOVALUE) ? "" : ",\"volumefractional\": " + previousSession.getVolumeFractional());
        }
        sb.append((previousSession.getVolumeDate() == null) ? "" : ",\"volumedate\": " + "\"" + previousSession.getVolumeDate().toYYYYMMDDString() + "\"");
        sb.append((previousSession.getOpenInterest() == ParserHelper.DDFAPI_NOVALUE) ? "" : ",\"openinterest\": " + previousSession.getOpenInterest());
        sb.append((previousSession.getOpenInterestDate() == null) ? "" : ",\"openinterestdate\": " + "\"" + previousSession.getOpenInterestDate().toYYYYMMDDString() + "\"");
        sb.append((previousSession.getSettlement() == ParserHelper.DDFAPI_NOVALUE) ? "" : ",\"settlement\": " + ParserHelper.float2string(previousSession.getSettlement(), baseCode, ParserHelper.PURE_DECIMAL));
        sb.append(",\"day\": " + ((previousSession.getDayCode() == '\0') ? "null" : "\"" + previousSession.getDayCode() + "\""));
        if (previousSession.getDay() != null) {
            String dt = LocalDate.from(previousSession.getDay().getDate()).format(DateTimeFormatter.ISO_DATE);
            sb.append(", \"date\": \"" + dt + "\"");
        } else {
            sb.append(", \"date\": \"null\"");
        }
        sb.append(", \"numtrades\": " + previousSession.getNumberOfTrades());
        sb.append(", \"pricevolume\": " + ParserHelper.float2string(previousSession.getPriceVolume(), 'A', ParserHelper.PURE_DECIMAL, false));
        sb.append(", \"tradetimestamp\": " +previousSession.getTradeTimestamp());
        sb.append(", \"lasttrade\": " + ((previousSession.getLastTrade() == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(previousSession.getLastTrade(), baseCode,ParserHelper.PURE_DECIMAL)));

        buildJsonOfficialBestBidOffer(previousSession, baseCode, sb);
        buildJsonReferenceVolatilityPrice(previousSession, baseCode, sb);
        buildJsonPriceLimits(previousSession, baseCode, sb);
        buildJsonMarketOpenInterest(previousSession, sb);
        buildJsonVwap(previousSession, baseCode, sb);
        sb.append(" }");

        sb.append("}");
        return sb.toString();
    }

    private void buildJsonBoloFields(StringBuilder sb, char baseCode) {
        String bidSize = (_bolbidsize == ParserHelper.DDFAPI_NOVALUE) ? "null" :  Integer.toString(_bolbidsize);
        String askSize = (_bolasksize == ParserHelper.DDFAPI_NOVALUE) ? "null" :  Integer.toString(_bolasksize);
        sb.append(", \"bolbid\": "+ ((_bolbid == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(_bolbid, baseCode, ParserHelper.PURE_DECIMAL)));
        sb.append(", \"bolbidsize\": " + bidSize);
        sb.append(", \"bolask\": " + ((_bolask == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(_bolask, baseCode, ParserHelper.PURE_DECIMAL)));
        sb.append(", \"bolasksize\": " + askSize);
    }

    private void buildJsonVwap(Session session, char baseCode, StringBuilder sb) {
        Vwap vwap = session.getVwapNew();
        if (vwap == null || vwap.getVwap() == ParserHelper.DDFAPI_NOVALUE) {
            return;
        }
        String p = (vwap.getVwap() == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(vwap.getVwap(), baseCode, ParserHelper.PURE_DECIMAL);
        sb.append(", \"vwap\": " + p);
    }

    private void buildJsonMarketOpenInterest(Session session, StringBuilder sb) {
        MarketOpenInterest marketOpenInterest = session.getMarketOpenInterest();
        if (marketOpenInterest == null || marketOpenInterest.getVolume() == 0) {
            return;
        }
        sb.append(", \"marketOpenInterest\": " + marketOpenInterest.getVolume());
        if (marketOpenInterest.getTradeDate() != 0) {
            DDFDate dt = DDFDate.fromTradeDate(marketOpenInterest.getTradeDate());
            if (dt != null) {
                String v = LocalDate.from(dt.getDate()).format(DateTimeFormatter.ISO_DATE);
                sb.append(", \"marketOpenInterestDate\": " + "\"" + v + "\"");
            }
        }
    }

    private void buildJsonPriceLimits(Session session, char baseCode, StringBuilder sb) {
        PriceLimits priceLimits = session.getPriceLimits();
        if (priceLimits == null ||
                (priceLimits.getLowerPriceLimit() == ParserHelper.DDFAPI_NOVALUE &&
                        priceLimits.getUpperPriceLimit() == ParserHelper.DDFAPI_NOVALUE)) {
            return;
        }
        sb.append(", \"upperPriceLimit\": " + ((priceLimits.getUpperPriceLimit() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                : ParserHelper.float2string(priceLimits.getUpperPriceLimit(), baseCode, ParserHelper.PURE_DECIMAL)));
        sb.append(", \"lowerPriceLimit\": " + ((priceLimits.getLowerPriceLimit() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                : ParserHelper.float2string(priceLimits.getLowerPriceLimit(), baseCode, ParserHelper.PURE_DECIMAL)));
    }

    private void buildJsonReferenceVolatilityPrice(Session session, char baseCode, StringBuilder sb) {

        ReferenceVolatilityPrice referenceVolatilityPrice = session.getReferenceVolatilityPrice();
        if (referenceVolatilityPrice == null ||
                (referenceVolatilityPrice.getAtm() == 0 && (referenceVolatilityPrice.getSurfaceDomain() == null || referenceVolatilityPrice.getSurfaceDomain().isBlank()) &&
                        referenceVolatilityPrice.getVolatility() == ParserHelper.DDFAPI_NOVALUE &&
                        referenceVolatilityPrice.getPremium() == ParserHelper.DDFAPI_NOVALUE &&
                        referenceVolatilityPrice.getDelta() == ParserHelper.DDFAPI_NOVALUE)) {
            return;
        }
        sb.append(", \"referenceVolatilityPrice\": {");
        if(referenceVolatilityPrice.getAtm() != 0) {
            sb.append(" \"atm\": " + referenceVolatilityPrice.getAtm() +", ");
        }
        if(referenceVolatilityPrice.getSurfaceDomain() != null && !referenceVolatilityPrice.getSurfaceDomain().isBlank()) {
            sb.append("\"surfaceDomain\": \"" + referenceVolatilityPrice.getSurfaceDomain() + "\", ");
        }
        String p = (referenceVolatilityPrice.getVolatility() == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(referenceVolatilityPrice.getVolatility(), BASECODE_DECIMALS_TWO, ParserHelper.PURE_DECIMAL);
        sb.append("\"volatility\": " + p);
        if(referenceVolatilityPrice.getPremium() != ParserHelper.DDFAPI_NOVALUE){
            p = (referenceVolatilityPrice.getPremium() == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(referenceVolatilityPrice.getPremium(), baseCode, ParserHelper.PURE_DECIMAL);
            sb.append(", \"premium\": " + p);
        }
        p = (referenceVolatilityPrice.getDelta() == ParserHelper.DDFAPI_NOVALUE) ? "null" : ParserHelper.float2string(referenceVolatilityPrice.getDelta(), BASECODE_DECIMALS_TWO, ParserHelper.PURE_DECIMAL);
        sb.append(", \"delta\": " + p);
        sb.append("}");
    }

    private void buildJsonOfficialBestBidOffer(Session session, char baseCode, StringBuilder sb) {
        OfficialBestBidOffer officialBestBidOffer = session.getOfficialBestBidOffer();
        if (officialBestBidOffer == null ||
                (officialBestBidOffer.getOfferPrice() == ParserHelper.DDFAPI_NOVALUE &&
                        officialBestBidOffer.getBidPrice() == ParserHelper.DDFAPI_NOVALUE)) {
            return;
        }
        sb.append(
                ", \"officialBid\": " + ((officialBestBidOffer.getBidPrice() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                        : ParserHelper.float2string(officialBestBidOffer.getBidPrice(), baseCode, ParserHelper.PURE_DECIMAL))
                        + ", \"officialAsk\": " + ((officialBestBidOffer.getOfferPrice() == ParserHelper.DDFAPI_NOVALUE) ? "null"
                        : ParserHelper.float2string(officialBestBidOffer.getOfferPrice(), baseCode, ParserHelper.PURE_DECIMAL)));
    }

    private float calcVolOi(Session session) {
        return (float) session.getVolume() / (float) session.getOpenInterest();
    }

    // Use Z session if it is for today and newer than primary session.
    private boolean isZSessionNewerThanCurrentSession() {
        if (_zSession == null || _zSession.getDay() == null)
            return false;

        ZonedDateTime zSessionDate = _zSession.getDay().getDate();

        // If not for today, return false.
        if (!zSessionDate.toLocalDate().equals(LocalDate.now(zSessionDate.getZone())))
            return false;

        // Is zSession date after primary session?
        return _combinedSession.getDay() == null || zSessionDate.toLocalDate().isAfter(_combinedSession.getDay().getDate().toLocalDate());
    }

    // Use Z session if it is for today and newer than primary session.
    private boolean isZSessionForCurrentSession() {
        if (_zSession == null || _zSession.getDay() == null || _combinedSession == null || _combinedSession.getDay() == null)
            return false;

        // Is zSession date after primary session?
        return _zSession.getDay().getDate().toLocalDate().equals(_combinedSession.getDay().getDate().toLocalDate());
    }

    public XMLNode toXMLNode() {
        return toXMLNode(true,true);
    }

    public XMLNode toXMLNode(boolean showBidAsk) {
        return toXMLNode(showBidAsk,true);
    }


    /**
     * Converts the Quote object into an XMLNode, which can then be used to
     * bring the Quote into a textual form.
     *
     * @param showBidAsk Will add bid and ask in the Object
     * @return <code>XMLNode</code> The XMLNode representing this Quote.
     */

    public XMLNode toXMLNode(boolean showBidAsk,boolean useRequestSymbol) {
        boolean usEquity = false;
        String exchange = this._symbolInfo.getExchange();
        boolean opra = this._symbolInfo.getExchange().equals("OPRA");
        boolean multiply100 = false;
        switch (exchange) {
            case "TSX":
            case "TSXV":
            case "TSX-V":
                multiply100 = true;
                break;
        }

        XMLNode node = new XMLNode("QUOTE");
        String symbol = this._requestSymbol != null && useRequestSymbol ? this._requestSymbol : _symbolInfo.getSymbol();
        // For XML always ensure to use the short symbol
        symbol = Symbol.getShortSymbolForDisplay(symbol);
        node.setAttribute("symbol", symbol);
        if (_symbolInfo.getLongSymbol() != null) {
            node.setAttribute("longsymbol", _symbolInfo.getLongSymbol());
        }
        node.setAttribute("name", _symbolInfo.getName());
        node.setAttribute("exchange", _symbolInfo.getExchange());
        node.setAttribute("basecode", "" + _symbolInfo.getBaseCode());
        node.setAttribute("pointvalue", "" + _symbolInfo.getPointValue());
        node.setAttribute("tickincrement", "" + _symbolInfo.getTickIncrement());

        boolean useZSessionAsCurrentSession = isZSessionNewerThanCurrentSession();
        boolean useZSessionForCurrentSession = isZSessionForCurrentSession();

        if ((_ddfExchange != null) && (_ddfExchange.length() > 0))
            node.setAttribute("ddfexchange", _ddfExchange);

        if (!useZSessionAsCurrentSession) {
            if (_flag != '\0')
                node.setAttribute("flag", "" + _flag);
        } else {
            node.setAttribute("flag", "p");
        }

        if (_marketCondition != MarketConditionType.NORMAL)
            node.setAttribute("marketcondition", "" + _marketCondition.getCode());

        if (_lastUpdated > 0)
            node.setAttribute("lastupdate", (new DDFDate(_lastUpdated)).toDDFString());

        if (showBidAsk) {
            if (_bid != ParserHelper.DDFAPI_NOVALUE)
                node.setAttribute("bid", Integer.toString(ParserHelper.float2int(_symbolInfo.getUnitCode(), _bid)));
            if (_bidSize != ParserHelper.DDFAPI_NOVALUE)
                node.setAttribute("bidsize", (multiply100 ? ""+(_bidSize * 100) : "" + _bidSize));
            if (_ask != ParserHelper.DDFAPI_NOVALUE)
                node.setAttribute("ask", Integer.toString(ParserHelper.float2int(_symbolInfo.getUnitCode(), _ask)));
            if (_askSize != ParserHelper.DDFAPI_NOVALUE)
                node.setAttribute("asksize", (multiply100 ? ""+(_askSize * 100) : "" + _askSize));
            if (opra && _ask != ParserHelper.DDFAPI_NOVALUE) {
                float midpoint = calcMidPoint();
                node.setAttribute("midpoint", Integer.toString(ParserHelper.float2int(_symbolInfo.getUnitCode(), midpoint)));
            }
        }

        if (useZSessionAsCurrentSession) {
            XMLNode n1 = _zSession.toZSessionXMLNode();
            n1.setAttribute("id", "combined");
            node.addNode(n1);

            XMLNode n2 = _combinedSession.toXMLNode();
            n2.setAttribute("id", "previous");
            node.addNode(n2);
        } else {
            XMLNode n1 = _combinedSession.toXMLNode(useZSessionForCurrentSession ? _zSession : null);
            n1.setAttribute("id", "combined");
            node.addNode(n1);

            XMLNode n2 = _previousSession.toXMLNode();
            n2.setAttribute("id", "previous");
            node.addNode(n2);
        }

        for (Session session : _sessions) {
            XMLNode n = session.toXMLNode();
            n.setAttribute("id", "session_" + n.getAttribute("day") + "_" + n.getAttribute("session"));
            node.addNode(n);
        }

        return node;
    }

    private float calcMidPoint() {
        float midpoint = (_ask + _bid) / 2;
        return midpoint;
    }

    /**
     * Takes in an XMLNode object, and parses this into a Quote object.
     *
     * @param node XML Quote Object
     * @return Quote
     */
    public static Quote fromXMLNode(XMLNode node) {

        if (!node.getName().equals("QUOTE"))
            return null;

        Quote qte = new Quote(new SymbolInfo(node.getAttribute("symbol"), node.getAttribute("name"),
                node.getAttribute("exchange"), node.getAttribute("basecode").charAt(0),
                ((node.getAttribute("pointvalue") != null) ? Float.parseFloat(node.getAttribute("pointvalue")) : 1.0f),
                ((node.getAttribute("tickincrement") != null) ? Integer.parseInt(node.getAttribute("tickincrement"))
                        : 1)));

        String s = node.getAttribute("ddfexchange");
        if (s != null)
            qte._ddfExchange = node.getAttribute("ddfexchange");

        s = node.getAttribute("flag");
        if ((s != null) && (s.length() > 0))
            qte._flag = s.charAt(0);

        s = node.getAttribute("marketcondition");
        if ((s != null) && (s.length() > 0))
            qte._marketCondition = MarketConditionType.getByCode(s.charAt(0));

        s = node.getAttribute("bid");
        if (s != null)
            qte._bid = ParserHelper.string2float(s, qte.getSymbolInfo().getBaseCode());

        s = node.getAttribute("bidsize");
        if (s != null)
            qte._bidSize = ParserHelper.string2int(s);

        s = node.getAttribute("ask");
        if (s != null)
            qte._ask = ParserHelper.string2float(s, qte.getSymbolInfo().getBaseCode());

        s = node.getAttribute("asksize");
        if (s != null)
            qte._askSize = ParserHelper.string2int(s);

        s = node.getAttribute("mode");
        if (s != null)
            qte._permission = s.charAt(0);

        s = node.getAttribute("lastupdate");
        if ((s != null) && (s.length() > 0))
            qte._lastUpdated = DDFDate.fromDDFString(s).getMillisCST();


        for (XMLNode n : node.getAllNodes("SESSION")) {
            Session session = new Session(qte);
            session.fromXMLNode(n);

            if (n.getAttribute("id").equals("combined"))
                qte._combinedSession = session;
            else if (n.getAttribute("id").equals("previous"))
                qte._previousSession = session;
            else
                qte._sessions.add(session);
        }
        return qte;
    }

    public boolean isTick() {
        return _message.getQuoteType().isTick();
    }

    public boolean isRefresh() {
        return _message.getQuoteType().isRefresh();
    }

    public long getSeqNo() {
        return _seqNo;
    }

    public void setSeqNo(long _seqNo) {
        this._seqNo = _seqNo;
    }

    public String getRequestSymbol() {
        return _requestSymbol;
    }

    public void setRequestSymbol(String symbol) {
        this._requestSymbol = symbol;
    }

    public long getMarketId() {
        return _marketId;
    }

    public void setMarketId(long v) {
        this._marketId = v;
    }

    public long getCacheTimeMs() {
        return _cacheTimeMs;
    }

    public void setCacheTimeMs(long _cacheTimeMs) {
        this._cacheTimeMs = _cacheTimeMs;
    }

    public void setCacheAge(CacheAge age) {
        this._cacheAge = age;
    }

    public CacheAge getCacheAge() {
        return this._cacheAge;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("si: " + _symbolInfo + " qteReqSym: " + _requestSymbol + " ");
        sb.append(" marketId: "+_marketId);
        sb.append(" seqNo " + _seqNo);
        if (this._combinedSession != null) {
            sb.append(" curSession: " + (this._combinedSession.getDay() != null ? this._combinedSession.getDay().getDate().toLocalDate() : ""));
            sb.append(" settle: "+this._combinedSession.getSettlement());
        }
        if (this._previousSession != null) {
            sb.append(" prevSession: " + (this._previousSession.getDay() != null ? this._previousSession.getDay().getDate().toLocalDate() : ""));
            sb.append(" settle: "+this._previousSession.getSettlement());
        }
        return sb.toString();
    }


}
