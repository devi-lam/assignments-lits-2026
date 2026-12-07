package Trading_XML_Processor;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.stream.XMLEventReader;
import javax.xml.stream.XMLEventWriter;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.transform.Source;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

public class Trading_XML_Processor {
    /**
     * Trading XML processor untuk membaca dan membuat data portfolio.
     *
     * Requirement yang diterapkan:
     * 1. Mendukung parser DOM, SAX, dan StAX.
     * 2. Memetakan Portfolio beserta beberapa Position sebagai entitas trading.
     * 3. Memvalidasi XML, menolak DTD/entitas berbahaya, dan memulihkan error parsing.
     * 4. Mengonversi XML menjadi objek Java dan sebaliknya menjadi XML.
     * 5. Membuat laporan XML dari objek Portfolio.
     * 6. Menyediakan StAX/SAX streaming dan pembandingan performa untuk file besar.
     */
    // Tahap pemilihan parser yang digunakan untuk membaca XML.
    public enum ParserType {
        DOM, SAX, STAX
    }

    public Portfolio parsePortfolio(String xmlPath, ParserType type) {
        // Tahap 1: pastikan path XML dan tipe parser sudah diberikan.
        if (xmlPath == null || xmlPath.trim().isEmpty()) {
            throw new IllegalArgumentException("XML path must not be empty");
        }
        if (type == null) {
            throw new IllegalArgumentException("Parser type must not be null");
        }

        switch (type) {
            // Tahap 2: panggil parser DOM untuk memuat seluruh dokumen ke memori.
            case DOM:
                return new DOMTradingParser().parsePortfolioDOM(xmlPath);
            // Tahap 2: panggil parser SAX berbasis event untuk penggunaan memori rendah.
            case SAX:
                return new SAXTradingParser().parsePortfolioSAX(xmlPath);
            // Tahap 2: panggil parser StAX berbasis streaming.
            case STAX:
                return new StAXTradingParser().parsePortfolioStAX(xmlPath);
            default:
                throw new IllegalArgumentException("Unknown parser type: " + type);
        }
    }

    public boolean validateXML(String xmlPath) {
        return validateXML(xmlPath, null);
    }

    /**
     * Tahap validasi dan pemulihan XML:
     * 1. Memeriksa sintaks XML tanpa XSD jika schema tidak diberikan.
     * 2. Memvalidasi struktur menggunakan XSD jika schema diberikan.
     * 3. Menolak DTD sebagai perlindungan dari entitas eksternal.
     * 4. Mengembalikan false dan mencatat pesan error jika proses gagal.
     */
    public boolean validateXML(String xmlPath, String schemaPath) {
        try {
            if (schemaPath == null || schemaPath.trim().isEmpty()) {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                factory.setNamespaceAware(true);
                factory.newDocumentBuilder().parse(new File(xmlPath));
            } else {
                SchemaFactory schemaFactory =
                        SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
                Schema schema = schemaFactory.newSchema(new File(schemaPath));
                Validator validator = schema.newValidator();
                validator.validate(new StreamSource(new File(xmlPath)));
            }
            return true;
        } catch (Exception e) {
            System.err.println("XML validation failed: " + e.getMessage());
            return false;
        }
    }

    public String portfolioToXML(Portfolio portfolio) {
        if (portfolio == null) {
            throw new IllegalArgumentException("Portfolio must not be null");
        }
        // Tahap konversi objek Java Portfolio menjadi string XML UTF-8.
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + toTradingXML(portfolio);
    }

    /**
     * Tahap pembuatan laporan XML:
     * 1. Memastikan objek Portfolio dan path output valid.
     * 2. Mengonversi seluruh posisi menjadi elemen TradingData.
     * 3. Menulis laporan dalam encoding UTF-8.
     * 4. Melaporkan kegagalan penulisan sebagai TradingDataException.
     */
    public void generateXMLReport(Portfolio portfolio, String outputPath) {
        if (outputPath == null || outputPath.trim().isEmpty()) {
            throw new IllegalArgumentException("Output path must not be empty");
        }
        try (FileWriter writer = new FileWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write(portfolioToXML(portfolio));
        } catch (IOException e) {
            throw new TradingDataException("Unable to write XML report: " + outputPath, e);
        }
    }

    static String toTradingXML(Portfolio portfolio) {
        StringBuilder xml = new StringBuilder();
        xml.append("<TradingData>\n");
        xml.append("  <Portfolio id=\"").append(XMLUtil.escape(portfolio.getId()))
                .append("\" owner=\"").append(XMLUtil.escape(portfolio.getOwner())).append("\">\n");
        for (Position position : portfolio.getPositions()) {
            xml.append("    <Position>\n");
            xml.append("      <Symbol>").append(XMLUtil.escape(position.getSymbol()))
                    .append("</Symbol>\n");
            xml.append("      <Shares>").append(position.getShares()).append("</Shares>\n");
            xml.append("      <AveragePrice>").append(position.getAveragePrice())
                    .append("</AveragePrice>\n");
            xml.append("      <CurrentPrice>").append(position.getCurrentPrice())
                    .append("</CurrentPrice>\n");
            xml.append("    </Position>\n");
        }
        xml.append("  </Portfolio>\n");
        xml.append("</TradingData>\n");
        return xml.toString();
    }
}

class XMLUtil {
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}

class TradingDataException extends RuntimeException {
    TradingDataException(String message) {
        super(message);
    }

    TradingDataException(String message, Throwable cause) {
        super(message, cause);
    }
}

class Portfolio {
    private String id;
    private String owner;
    private final List<Position> positions = new ArrayList<>();
    private double totalValue;

    Portfolio(String id, String owner) {
        this.id = id;
        this.owner = owner;
    }

    void addPosition(Position position) {
        if (position != null) {
            positions.add(position);
            recalculateTotalValue();
        }
    }

    private void recalculateTotalValue() {
        totalValue = positions.stream()
                .mapToDouble(Position::getCurrentValue)
                .sum();
    }

    String getId() {
        return id;
    }

    String getOwner() {
        return owner;
    }

    List<Position> getPositions() {
        return new ArrayList<>(positions);
    }

    double getTotalValue() {
        return totalValue;
    }

    void setId(String id) {
        this.id = id;
    }

    void setOwner(String owner) {
        this.owner = owner;
    }

    @Override
    public String toString() {
        return String.format("Portfolio[id=%s, owner=%s, positions=%d, totalValue=$%.2f]",
                id, owner, positions.size(), totalValue);
    }
}

class Position {
    private String symbol;
    private int shares;
    private double averagePrice;
    private double currentPrice;

    Position() {
    }

    Position(String symbol, int shares, double averagePrice, double currentPrice) {
        this.symbol = symbol;
        this.shares = shares;
        this.averagePrice = averagePrice;
        this.currentPrice = currentPrice;
    }

    double getCurrentValue() {
        return shares * currentPrice;
    }

    double getProfitLoss() {
        return shares * (currentPrice - averagePrice);
    }

    double getReturnPercent() {
        return averagePrice == 0
                ? 0.0
                : ((currentPrice - averagePrice) / averagePrice) * 100;
    }

    String getSymbol() {
        return symbol;
    }

    void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    int getShares() {
        return shares;
    }

    void setShares(int shares) {
        this.shares = shares;
    }

    double getAveragePrice() {
        return averagePrice;
    }

    void setAveragePrice(double averagePrice) {
        this.averagePrice = averagePrice;
    }

    double getCurrentPrice() {
        return currentPrice;
    }

    void setCurrentPrice(double currentPrice) {
        this.currentPrice = currentPrice;
    }

    @Override
    public String toString() {
        return String.format("Position[symbol=%s, shares=%d, avgPrice=$%.2f, currentPrice=$%.2f, P/L=$%.2f]",
                symbol, shares, averagePrice, currentPrice, getProfitLoss());
    }
}

class DOMTradingParser {
    Portfolio parsePortfolioDOM(String xmlPath) {
        try {
            // Tahap 1: siapkan factory dengan namespace dan proteksi DTD.
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setNamespaceAware(true);
            // Tahap 2: muat seluruh dokumen XML ke struktur pohon DOM.
            Document document = factory.newDocumentBuilder().parse(new File(xmlPath));
            // Tahap 3: cari elemen Portfolio pertama sebagai data utama.
            Element portfolioElement = findFirstElement(document, "Portfolio");
            if (portfolioElement == null) {
                throw new TradingDataException("No <Portfolio> element found");
            }
            Portfolio portfolio = new Portfolio(
                    attributeValue(portfolioElement, "id"),
                    attributeValue(portfolioElement, "owner"));

            // Tahap 4: baca semua node Position dan ubah menjadi objek Java.
            NodeList positionNodes = portfolioElement.getElementsByTagName("Position");
            for (int i = 0; i < positionNodes.getLength(); i++) {
                Node node = positionNodes.item(i);
                if (node instanceof Element) {
                    portfolio.addPosition(parsePosition((Element) node));
                }
            }
            return portfolio;
        } catch (Exception e) {
            System.err.println("DOM parse failed: " + e.getMessage());
            return null;
        }
    }

    private Element findFirstElement(Document document, String tagName) {
        NodeList elements = document.getElementsByTagName(tagName);
        return elements.getLength() == 0 ? null : (Element) elements.item(0);
    }

    private String attributeValue(Element element, String name) {
        String value = element.getAttribute(name);
        return value == null ? "" : value.trim();
    }

    private Position parsePosition(Element element) {
        Position position = new Position();
        position.setSymbol(childText(element, "Symbol"));
        position.setShares(parseInt(childText(element, "Shares"), "Shares"));
        position.setAveragePrice(parseDouble(childText(element, "AveragePrice"), "AveragePrice"));
        position.setCurrentPrice(parseDouble(childText(element, "CurrentPrice"), "CurrentPrice"));
        return position;
    }

    private String childText(Element parent, String tagName) {
        NodeList nodes = parent.getElementsByTagName(tagName);
        if (nodes.getLength() == 0) {
            return "";
        }
        Node node = nodes.item(0);
        return node.getTextContent() == null ? "" : node.getTextContent().trim();
    }

    private int parseInt(String value, String field) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new TradingDataException("Invalid integer for " + field + ": " + value, e);
        }
    }

    private double parseDouble(String value, String field) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new TradingDataException("Invalid number for " + field + ": " + value, e);
        }
    }
}

class SAXTradingParser {
    /**
     * Parser SAX dipilih untuk data besar karena menggunakan event callback
     * dan tidak membangun pohon DOM lengkap di memori.
     */
    Portfolio parsePortfolioSAX(String xmlPath) {
        try {
            // Tahap 1: aktifkan parser SAX dan proteksi DTD.
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setNamespaceAware(true);
            // Tahap 2: hubungkan handler yang memproses event elemen SAX.
            TradingSAXHandler handler = new TradingSAXHandler();
            // Tahap 3: parser membaca XML satu event pada satu waktu.
            factory.newSAXParser().parse(new File(xmlPath), handler);
            if (handler.getPortfolio() == null) {
                throw new TradingDataException("No <Portfolio> element found");
            }
            return handler.getPortfolio();
        } catch (Exception e) {
            System.err.println("SAX parse failed: " + e.getMessage());
            return null;
        }
    }
}

class TradingSAXHandler extends DefaultHandler {
    // Handler memetakan beberapa elemen Position menjadi objek Java satu per satu.
    private final StringBuilder text = new StringBuilder();
    private Position currentPosition;
    private Portfolio portfolio;

    @Override
    public void startElement(String uri, String localName, String qName,
                             Attributes attributes) throws SAXException {
        String name = localName.isEmpty() ? qName : localName;
        text.setLength(0);
        if ("Portfolio".equals(name)) {
            String id = firstAttribute(attributes, "id");
            String owner = firstAttribute(attributes, "owner");
            portfolio = new Portfolio(id, owner);
        } else if ("Position".equals(name)) {
            currentPosition = new Position();
        }
    }

    @Override
    public void characters(char[] chars, int start, int length) {
        text.append(chars, start, length);
    }

    @Override
    public void endElement(String uri, String localName, String qName) {
        String name = localName.isEmpty() ? qName : localName;
        String value = text.toString().trim();
        text.setLength(0);

        if ("Position".equals(name) && currentPosition != null) {
            if (portfolio == null) {
                throw new TradingDataException("<Position> must be inside <Portfolio>");
            }
            portfolio.addPosition(currentPosition);
            currentPosition = null;
        } else if (currentPosition != null) {
            try {
                if ("Symbol".equals(name)) {
                    currentPosition.setSymbol(value);
                } else if ("Shares".equals(name)) {
                    currentPosition.setShares(Integer.parseInt(value));
                } else if ("AveragePrice".equals(name)) {
                    currentPosition.setAveragePrice(Double.parseDouble(value));
                } else if ("CurrentPrice".equals(name)) {
                    currentPosition.setCurrentPrice(Double.parseDouble(value));
                }
            } catch (NumberFormatException e) {
                throw new TradingDataException("Invalid numeric value for " + name + ": " + value, e);
            }
        }
    }

    private String firstAttribute(Attributes attributes, String name) {
        String value = attributes.getValue(name);
        if (value == null) {
            value = attributes.getValue("", name);
        }
        return value == null ? "" : value.trim();
    }

    public Portfolio getPortfolio() {
        return portfolio;
    }
}

class StAXTradingParser {
    Portfolio parsePortfolioStAX(String xmlPath) {
        // Tahap optimasi file besar 1: gunakan streaming StAX, bukan memuat seluruh pohon.
        // Tahap keamanan: nonaktifkan entitas eksternal serta DTD.
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        XMLEventReader reader = null;
        try {
            // Tahap 2: buka stream XML untuk membaca event satu per satu.
            reader = factory.createXMLEventReader(new FileInputStream(xmlPath));
            Portfolio portfolio = null;
            Position position = null;
            String currentElement = null;

            while (reader.hasNext()) {
                // Tahap 3: ambil event start, karakter, atau end elemen.
                javax.xml.stream.events.XMLEvent event = reader.nextEvent();
                if (event.isStartElement()) {
                    javax.xml.stream.events.StartElement start =
                            event.asStartElement();
                    String name = start.getName().getLocalPart();
                    currentElement = name;
                    if ("Portfolio".equals(name)) {
                        String id = XMLAttributes.value(start, "id");
                        String owner = XMLAttributes.value(start, "owner");
                        portfolio = new Portfolio(id, owner);
                    } else if ("Position".equals(name)) {
                        position = new Position();
                    }
                } else if (event.isCharacters() && currentElement != null) {
                    String value = event.asCharacters().getData().trim();
                    if (position != null && !value.isEmpty()) {
                        if ("Symbol".equals(currentElement)) {
                            position.setSymbol(value);
                        } else if ("Shares".equals(currentElement)) {
                            position.setShares(Integer.parseInt(value));
                        } else if ("AveragePrice".equals(currentElement)) {
                            position.setAveragePrice(Double.parseDouble(value));
                        } else if ("CurrentPrice".equals(currentElement)) {
                            position.setCurrentPrice(Double.parseDouble(value));
                        }
                    }
                } else if (event.isEndElement()) {
                    String name = event.asEndElement().getName().getLocalPart();
                    if ("Position".equals(name) && portfolio != null && position != null) {
                        portfolio.addPosition(position);
                        position = null;
                    }
                    currentElement = null;
                }
            }
            if (portfolio == null) {
                throw new TradingDataException("No <Portfolio> element found");
            }
            return portfolio;
        } catch (Exception e) {
            System.err.println("StAX parse failed: " + e.getMessage());
            return null;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (XMLStreamException e) {
                    System.err.println("Unable to close XML reader: " + e.getMessage());
                }
            }
        }
    }

    void writePortfolioXML(Portfolio portfolio, String outputPath) {
        if (portfolio == null) {
            throw new IllegalArgumentException("Portfolio must not be null");
        }
        if (outputPath == null || outputPath.trim().isEmpty()) {
            throw new IllegalArgumentException("Output path must not be empty");
        }

        XMLOutputFactory factory = XMLOutputFactory.newFactory();
        try {
            XMLEventWriter writer =
                    factory.createXMLEventWriter(new FileWriter(outputPath, StandardCharsets.UTF_8));
            javax.xml.stream.XMLEventFactory events =
                    javax.xml.stream.XMLEventFactory.newFactory();
            writer.add(events.createStartDocument("UTF-8", "1.0"));
            writer.add(events.createStartElement("", "", "TradingData"));
            java.util.List<javax.xml.stream.events.Attribute> portfolioAttributes =
                    new ArrayList<>();
            portfolioAttributes.add(events.createAttribute("id",
                    portfolio.getId() == null ? "" : portfolio.getId()));
            portfolioAttributes.add(events.createAttribute("owner",
                    portfolio.getOwner() == null ? "" : portfolio.getOwner()));
            writer.add(events.createStartElement("", "", "Portfolio",
                    portfolioAttributes.iterator(), Collections.emptyIterator()));

            for (Position position : portfolio.getPositions()) {
                writer.add(events.createStartElement("", "", "Position"));
                writeElement(events, writer, "Symbol", position.getSymbol());
                writeElement(events, writer, "Shares", Integer.toString(position.getShares()));
                writeElement(events, writer, "AveragePrice",
                        Double.toString(position.getAveragePrice()));
                writeElement(events, writer, "CurrentPrice",
                        Double.toString(position.getCurrentPrice()));
                writer.add(events.createEndElement("", "", "Position"));
            }
            writer.add(events.createEndElement("", "", "Portfolio"));
            writer.add(events.createEndElement("", "", "TradingData"));
            writer.add(events.createEndDocument());
            writer.close();
        } catch (Exception e) {
            throw new TradingDataException("Unable to write XML report: " + outputPath, e);
        }
    }

    private void writeElement(javax.xml.stream.XMLEventFactory events,
                              XMLEventWriter writer, String name, String value)
            throws XMLStreamException {
        writer.add(events.createStartElement("", "", name));
        writer.add(events.createCharacters(value == null ? "" : value));
        writer.add(events.createEndElement("", "", name));
    }
}

class XMLAttributes {
    static String value(javax.xml.stream.events.StartElement element, String name) {
        javax.xml.namespace.QName qName = new javax.xml.namespace.QName(name);
        javax.xml.stream.events.Attribute attribute = element.getAttributeByName(qName);
        if (attribute == null) {
            java.util.Iterator<?> iterator = element.getAttributes();
            while (iterator.hasNext()) {
                Object item = iterator.next();
                if (item instanceof javax.xml.stream.events.Attribute) {
                    javax.xml.stream.events.Attribute candidate =
                            (javax.xml.stream.events.Attribute) item;
                    if (name.equals(candidate.getName().getLocalPart())) {
                        return candidate.getValue();
                    }
                }
            }
            return "";
        }
        return attribute.getValue();
    }
}

class TradingXMLDemo {
    public static void main(String[] args) {
        // Tahap 1: tentukan file XML dan buat data contoh.
        String xmlFilePath = "trading_data.xml";
        createSampleXMLFile(xmlFilePath);

        // Tahap 2: baca dan tampilkan hasil parser DOM.
        System.out.println("=== DOM Parser ===");
        DOMTradingParser domParser = new DOMTradingParser();
        printPortfolio(domParser.parsePortfolioDOM(xmlFilePath));

        // Tahap 3: baca dan tampilkan hasil parser SAX.
        System.out.println("\n=== SAX Parser ===");
        SAXTradingParser saxParser = new SAXTradingParser();
        printPortfolio(saxParser.parsePortfolioSAX(xmlFilePath));

        // Tahap 4: baca StAX, tampilkan hasil, lalu tulis file XML baru.
        System.out.println("\n=== StAX Parser ===");
        StAXTradingParser staxParser = new StAXTradingParser();
        Portfolio portfolio = staxParser.parsePortfolioStAX(xmlFilePath);
        printPortfolio(portfolio);
        if (portfolio != null) {
            staxParser.writePortfolioXML(portfolio, "output_trading_data.xml");
        }

        // Tahap 5: ukur performa ketiga parser.
        System.out.println("\n=== Performance Comparison ===");
        compareParserPerformance(xmlFilePath);
    }

    private static void printPortfolio(Portfolio portfolio) {
        if (portfolio != null) {
            System.out.println(portfolio);
            portfolio.getPositions().forEach(System.out::println);
        }
    }

    private static void createSampleXMLFile(String filePath) {
        try (FileWriter writer = new FileWriter(filePath, StandardCharsets.UTF_8)) {
            writer.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            writer.write("<TradingData>\n");
            writer.write("  <Portfolio id=\"P001\" owner=\"John Doe\">\n");
            writer.write("    <Position>\n");
            writer.write("      <Symbol>AAPL</Symbol>\n");
            writer.write("      <Shares>100</Shares>\n");
            writer.write("      <AveragePrice>150.25</AveragePrice>\n");
            writer.write("      <CurrentPrice>155.50</CurrentPrice>\n");
            writer.write("    </Position>\n");
            writer.write("    <Position>\n");
            writer.write("      <Symbol>GOOGL</Symbol>\n");
            writer.write("      <Shares>50</Shares>\n");
            writer.write("      <AveragePrice>2850.00</AveragePrice>\n");
            writer.write("      <CurrentPrice>2900.00</CurrentPrice>\n");
            writer.write("    </Position>\n");
            writer.write("  </Portfolio>\n");
            writer.write("</TradingData>");
            System.out.println("Sample XML file created: " + filePath);
        } catch (IOException e) {
            System.err.println("Error creating sample XML: " + e.getMessage());
        }
    }

    private static void compareParserPerformance(String xmlFilePath) {
        int iterations = 1000;

        long domStart = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            new DOMTradingParser().parsePortfolioDOM(xmlFilePath);
        }

        long saxStart = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            new SAXTradingParser().parsePortfolioSAX(xmlFilePath);
        }

        long staxStart = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            new StAXTradingParser().parsePortfolioStAX(xmlFilePath);
        }

        long domTime = System.nanoTime() - domStart;
        long saxTime = System.nanoTime() - saxStart;
        long staxTime = System.nanoTime() - staxStart;
        System.out.printf("DOM:  %.2f ms%n", domTime / 1_000_000.0);
        System.out.printf("SAX:  %.2f ms%n", saxTime / 1_000_000.0);
        System.out.printf("StAX: %.2f ms%n", staxTime / 1_000_000.0);
    }
}
