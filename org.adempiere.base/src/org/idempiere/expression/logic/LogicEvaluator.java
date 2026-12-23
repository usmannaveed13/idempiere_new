/***********************************************************************
 * This file is part of iDempiere ERP Open Source                      *
 * http://www.idempiere.org                                            *
 *                                                                     *
 * Copyright (C) Contributors                                          *
 *                                                                     *
 * This program is free software; you can redistribute it and/or       *
 * modify it under the terms of the GNU General Public License         *
 * as published by the Free Software Foundation; either version 2      *
 * of the License, or (at your option) any later version.              *
 *                                                                     *
 * This program is distributed in the hope that it will be useful,     *
 * but WITHOUT ANY WARRANTY; without even the implied warranty of      *
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the        *
 * GNU General Public License for more details.                        *
 *                                                                     *
 * You should have received a copy of the GNU General Public License   *
 * along with this program; if not, write to the Free Software         *
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,          *
 * MA 02110-1301, USA.                                                 *
 *                                                                     *
 * Contributors:                                                       *
 * - hengsin                         								   *
 **********************************************************************/
package org.idempiere.expression.logic;

import java.util.logging.Level;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.misc.ParseCancellationException;
import org.compiere.util.CLogger;
import org.compiere.util.Evaluatee;

/**
 * Static method for evaluation of logic expression
 * @author hengsin
 */
public final class LogicEvaluator {

	private final static CLogger s_log = CLogger.getCLogger(LogicEvaluator.class);
	
	private LogicEvaluator() {
	}

	/**
	 *	Evaluate Logic Expression.<br/>
	 *  <pre>
	 *  {@code
	 *  format: <negate>(<expression> [<logic> <expression>]).
	 *  <negate>: $!.
	 *  <expression>: @<context>@<comparison><value>.
	 *  <logic>: | or & (Example '@AD_Table@=Test | @Language@=GERGER).
	 *  <comparison>: = | ! | ^ | < | > | <= | >= | ~ (Equal, Not Equal, Not Equal, Less Than, 
	 *  Greater Than, Less Than or Equal, Greater Than or Equal, Regular Expression Match).
	 *  <Regular Expression Match>: <input string> ~ '<regular expression>'.
	 *  <List>: value1,value2,value3 (Example '@CalculationType@=A,R,S').
	 *  <context>: any global or window context.
	 *  <value>: strings can be with ' or ".
	 *  <logic operators>: AND or OR with the previous result from left to right.
	 *  <()>: override the default left to right evaluation order (Example '@GrandTotal@=0 |(@GrandTotal@>0 & @PaymentRule@=X)").
	 *  }
	 *  </pre>
	 *  @param source class implementing get_ValueAsString(variable)
	 *  @param logic logic expression
	 *  @return logic evaluation result
	 */
	public static boolean evaluateLogic (Evaluatee source, String logic) {
		logic = lescoCompiereLogic(logic);
		final String lescoLogic = logic;
		SimpleBooleanLexer lexer = new SimpleBooleanLexer(CharStreams.fromString(logic));
		// LESCO: the lexer printed "token recognition error" to the console on every field refresh; now logged once per logic
		lexer.removeErrorListeners();
		lexer.addErrorListener(new org.antlr.v4.runtime.BaseErrorListener() {
			@Override
			public void syntaxError(org.antlr.v4.runtime.Recognizer<?, ?> recognizer, Object offendingSymbol, int line, int charPositionInLine,
					String msg, org.antlr.v4.runtime.RecognitionException e) {
				if (LESCO_LOGGED_ERRORS.add("lexer:" + lescoLogic))
					s_log.warning("Logic=" + lescoLogic + " line " + line + ":" + charPositionInLine + " " + msg);
			}
		});
	    SimpleBooleanParser parser = new SimpleBooleanParser(new CommonTokenStream(lexer));
	    parser.removeErrorListeners();
	    parser.addErrorListener(ThrowingErrorListener.INSTANCE);
	    try {
		    Object result = new EvaluationVisitor(source).visit(parser.parse());
		    if (result != null && result instanceof Boolean) {
		    	return (boolean) result;
		    } else {
		    	// LESCO: e.g. Compiere column read only logic "1" (CS Status) - false as in Compiere; logged once per logic, not on every refresh
		    	if (LESCO_LOGGED_ERRORS.add(logic))
		    		s_log.severe ("Logic does not comply with format "
						+ "'<expression> [<logic> <expression>]' => " + logic);
				return false;
		    }
	    } catch (ParseCancellationException e) {
	    	// LESCO: a broken logic is evaluated again on every field refresh; the full stack trace only once per logic
	    	if (LESCO_LOGGED_ERRORS.add(logic))
	    		s_log.log(Level.SEVERE, "Logic="+logic+" Error="+e.getMessage(), e);
	    	else if (s_log.isLoggable(Level.FINE))
	    		s_log.fine("Logic="+logic+" Error="+e.getMessage());
	    	return false;
	    }
	}

	/** LESCO: logic texts that already wrote their parse error with stack trace */
	private static final java.util.Set<String> LESCO_LOGGED_ERRORS = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/** LESCO: a Compiere part "@Var@ != value" ('!' followed by '=') up to the next &, | or ) */
	private static final java.util.regex.Pattern LESCO_COMPIERE_NE = java.util.regex.Pattern.compile(
			"@[^@]*@\\s*!=\\s*(?:'[^']*'|\"[^\"]*\"|[^&|)]*?)\\s*(?=[&|)]|$)");

	/** LESCO: logic text as written in the AD -> text that is evaluated (the same text when iDempiere can parse it) */
	private static final java.util.Map<String, String> LESCO_EVALUATED = new java.util.concurrent.ConcurrentHashMap<>();

	/**
	 * LESCO: the Application Dictionary is shared with Compiere, whose Evaluator accepted logic that iDempiere's parser rejects. A logic that
	 * iDempiere parses is NEVER changed. Only a logic that does not parse is rewritten to what Compiere evaluated (lone quote, "!=", unquoted
	 * text with blanks); the result is remembered, so the check runs once per logic text.
	 */
	static String lescoCompiereLogic(String logic) {
		if (logic == null || logic.isEmpty())
			return logic;
		String done = LESCO_EVALUATED.get(logic);
		if (done != null)
			return done;
		String result = lescoParses(logic) ? logic
				: lescoCompiereNotEqual(lescoCompiereSpacedText(lescoCompiereLoneQuote(logic)));
		if (LESCO_EVALUATED.size() < 20000)
			LESCO_EVALUATED.put(logic, result);
		return result;
	}

	/** true = iDempiere's lexer and parser accept the logic without any error (nothing is logged) */
	static boolean lescoParses(String logic) {
		final boolean[] ok = { true };
		org.antlr.v4.runtime.BaseErrorListener listener = new org.antlr.v4.runtime.BaseErrorListener() {
			@Override
			public void syntaxError(org.antlr.v4.runtime.Recognizer<?, ?> recognizer, Object offendingSymbol, int line, int charPositionInLine,
					String msg, org.antlr.v4.runtime.RecognitionException e) {
				ok[0] = false;
			}
		};
		try {
			SimpleBooleanLexer lexer = new SimpleBooleanLexer(CharStreams.fromString(logic));
			lexer.removeErrorListeners();
			lexer.addErrorListener(listener);
			SimpleBooleanParser parser = new SimpleBooleanParser(new CommonTokenStream(lexer));
			parser.removeErrorListeners();
			parser.addErrorListener(listener);
			parser.parse();
		} catch (RuntimeException e) {
			return false;
		}
		return ok[0];
	}

	/** LESCO: a part "@Var@ ! text" without quotes, up to the next &, | or ) */
	private static final java.util.regex.Pattern LESCO_SPACED_TEXT = java.util.regex.Pattern.compile(
			"(@[^@]*@\\s*[!=^]\\s*)([^'\"&|()\\s@=!<>^][^'\"&|()@]*?)(?=\\s*(?:[&|)]|$))");

	/**
	 * LESCO (shared Compiere AD, e.g. "@DocStatus@!Submitted Application & @DocStatus@!Re-opened ..."): Compiere trimmed the text after the
	 * operator and compared it as it was. iDempiere needs quotes for a text with a blank or a '-' (not a number), so it is put in quotes.
	 */
	static String lescoCompiereSpacedText(String logic) {
		if (logic == null)
			return logic;
		return LESCO_SPACED_TEXT.matcher(logic).replaceAll(m -> {
			String value = m.group(2);
			boolean quote = value.matches(".*\\s.*") || (value.indexOf('-') >= 0 && !value.matches("-?[0-9.]+"));
			return java.util.regex.Matcher.quoteReplacement(m.group(1) + (quote ? "'" + value + "'" : value));
		});
	}

	/** LESCO: a part "@Var@ ! '" / "@Var@ = '" whose quote is never closed (next is only blanks, then | or & or the end) */
	private static final java.util.regex.Pattern LESCO_LONE_QUOTE = java.util.regex.Pattern.compile(
			"(@[^@]*@\\s*[!=^]\\s*)'(?=\\s*(?:[&|)]|$))");

	/**
	 * LESCO (shared Compiere AD, e.g. Adjust PTV Fee 1000385 field Type: "@Status@! 'Editing Allowed' & @Status@! ' | @ISVD@=1"): Compiere's
	 * Evaluator replaced every quote by a blank and trimmed, so a lone quote meant the empty text, the same as ''. Only used when the number of
	 * single quotes is odd (a closed logic is never changed).
	 */
	static String lescoCompiereLoneQuote(String logic) {
		if (logic == null || logic.indexOf('\'') < 0)
			return logic;
		int quotes = 0;
		for (int i = 0; i < logic.length(); i++) {
			if (logic.charAt(i) == '\'')
				quotes++;
		}
		if (quotes % 2 == 0)
			return logic;
		return LESCO_LONE_QUOTE.matcher(logic).replaceAll("$1''");
	}

	/**
	 * LESCO (shared Compiere AD, e.g. CP-52 windows 1000731 / 1000743): Compiere's Evaluator split each part of a logic on the operator
	 * characters "!=^><"; a part written "@X@!=1" gave 4 tokens instead of 3, so Compiere logged an error and took THAT PART as false,
	 * while the other "|" / "&" parts still counted (Compiere.jar org.compiere.util.Evaluator.evaluateLogicTuple). iDempiere's parser
	 * rejects the whole logic instead. Such a part is replaced by "false" here, which gives the Compiere result. Logic without "!=" is
	 * returned unchanged ("!=" never parses in iDempiere, so no valid iDempiere logic changes).
	 */
	static String lescoCompiereNotEqual(String logic) {
		if (logic == null || logic.indexOf("!=") < 0)
			return logic;
		return LESCO_COMPIERE_NE.matcher(logic).replaceAll("false");
	}
	
	/**
	 * Throw exception if logic expression is not valid
	 * @param logic
	 * @throws ParseCancellationException
	 */
	public static void validate(String logic) {
		SimpleBooleanLexer lexer = new SimpleBooleanLexer(CharStreams.fromString(logic));
	    SimpleBooleanParser parser = new SimpleBooleanParser(new CommonTokenStream(lexer));
	    parser.removeErrorListeners();
	    parser.addErrorListener(ThrowingErrorListener.INSTANCE);
	    parser.parse();
	}
}
