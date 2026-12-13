package com.testmanager.analyzer.sql;

import java.io.StringReader;
import java.util.ArrayDeque;
import java.util.Deque;

import javax.xml.XMLConstants;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.Locator;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.DefaultHandler;

/**
 * SAX reader for MyBatis mappers (design 5.2): external DTDs and external entities are never
 * loaded (XXE), but a DOCTYPE is allowed because mapper files normally declare one.
 * The Locator gives each element's start and end line.
 */
public final class SecureXmlReader {

    private SecureXmlReader() {
    }

    public static XNode parse(String content) throws Exception {
        SAXParserFactory f = SAXParserFactory.newInstance();
        f.setNamespaceAware(false);
        f.setValidating(false);
        f.setXIncludeAware(false);
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setFeature("http://xml.org/sax/features/external-general-entities", false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        XMLReader reader = f.newSAXParser().getXMLReader();
        reader.setEntityResolver((publicId, systemId) -> new InputSource(new StringReader("")));
        Handler h = new Handler(content);
        reader.setContentHandler(h);
        reader.setErrorHandler(h);
        reader.parse(new InputSource(new StringReader(content)));
        return h.root;
    }

    private static final class Handler extends DefaultHandler {
        private final String[] lines;
        private final Deque<XNode> stack = new ArrayDeque<>();
        private Locator locator;
        private XNode root;

        Handler(String content) {
            this.lines = content.split("\r?\n", -1);
        }

        @Override
        public void setDocumentLocator(Locator locator) {
            this.locator = locator;
        }

        @Override
        public void startElement(String uri, String localName, String qName, Attributes atts) {
            XNode n = new XNode(qName);
            for (int i = 0; i < atts.getLength(); i++) {
                n.attrs.put(atts.getQName(i), atts.getValue(i));
            }
            n.beginLine = startTagLine(qName, locator.getLineNumber());
            if (stack.isEmpty()) {
                root = n;
            } else {
                stack.peek().children.add(n);
            }
            stack.push(n);
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            XNode n = stack.pop();
            n.endLine = locator.getLineNumber();
        }

        @Override
        public void characters(char[] ch, int start, int length) {
            if (!stack.isEmpty()) {
                stack.peek().children.add(new String(ch, start, length));
            }
        }

        /** The Locator points at the end of the start tag; walk back to the line holding "<name". */
        private int startTagLine(String name, int endOfTagLine) {
            for (int l = endOfTagLine; l >= 1 && l > endOfTagLine - 30; l--) {
                if (l - 1 < lines.length && lines[l - 1].contains("<" + name)) {
                    return l;
                }
            }
            return endOfTagLine;
        }
    }
}
