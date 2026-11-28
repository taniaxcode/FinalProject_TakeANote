package com.example.takeanote.controller.asignatura.ia;

import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public final class AiResultViewBuilder {

    private AiResultViewBuilder() {
    }

    public static Node build(AiStudioMode mode, String resultado, Function<String, String> tr) {
        AiStudioMode safeMode = mode == null ? AiStudioMode.SUMMARY : mode;
        String text = normalizarTextoVisible(resultado == null ? "" : resultado.trim());

        if (text.isBlank()) {
            return placeholder("Todavía no hay resultado generado.");
        }

        return switch (safeMode) {
            case SUMMARY -> buildSummary(text, tr);
            case PRESENTATION -> buildPresentation(text, tr);
            case MIND_MAP -> buildMindMap(text, tr);
            case FLASHCARDS -> buildFlashcards(text, tr);
            case QUIZ -> buildQuiz(text, tr);
        };
    }

    public static Node placeholder(String message) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(18));
        box.setAlignment(Pos.CENTER_LEFT);
        box.setFillWidth(true);
        box.setStyle(cardStyle());

        Label body = createLabel(
                normalizarTextoVisible(message),
                """
                -fx-font-size: 14px;
                -fx-font-weight: bold;
                -fx-text-fill: #111827;
                -fx-line-spacing: 4px;
                """
        );

        box.getChildren().add(body);
        return box;
    }

    private static Node buildSummary(String text, Function<String, String> tr) {
        VBox page = new VBox(14);
        page.setFillWidth(true);
        page.setStyle("""
                -fx-background-color: white;
                -fx-background-radius: 20;
                -fx-border-color: #e5e7eb;
                -fx-border-radius: 20;
                -fx-padding: 22;
                """);

        Label badge = createLabel(
                safeTr(tr, "subjects.ai.mode.audioSummary", "Resumen"),
                """
                -fx-background-color: #eef2ff;
                -fx-background-radius: 999;
                -fx-padding: 6 12 6 12;
                -fx-font-size: 12px;
                -fx-font-weight: bold;
                -fx-text-fill: #3730a3;
                """
        );

        Label title = createLabel(
                extractSummaryTitle(text),
                """
                -fx-font-size: 20px;
                -fx-font-weight: bold;
                -fx-text-fill: #111827;
                """
        );

        Label body = createLabel(
                cleanSummaryBody(text),
                """
                -fx-font-size: 13.5px;
                -fx-text-fill: #374151;
                -fx-line-spacing: 5px;
                """
        );

        page.getChildren().addAll(badge, title, body);
        return page;
    }

    private static Node buildPresentation(String text, Function<String, String> tr) {
        VBox root = rootBox();

        Label mainTitle = sectionTitle(safeTr(tr, "subjects.ai.mode.presentation", "Presentación"));
        root.getChildren().add(mainTitle);

        FlowPane slides = new FlowPane();
        slides.setHgap(14);
        slides.setVgap(14);
        slides.setPadding(new Insets(4, 0, 0, 0));

        List<String> slideBlocks = splitByKeyword(text, "diapositiva", "slide", "folie");

        if (slideBlocks.isEmpty()) {
            slideBlocks = splitBlocks(text);
        }

        int slideNumber = 1;

        for (String block : slideBlocks) {
            VBox card = createCard("Diapositiva " + slideNumber, cleanMarkdown(block));
            card.setPrefWidth(280);
            card.setMinHeight(170);
            slides.getChildren().add(card);
            slideNumber++;
        }

        root.getChildren().add(slides);
        return root;
    }

    private static Node buildMindMap(String text, Function<String, String> tr) {
        String centralIdea = extractMindMapCentralIdea(text);
        List<MindMapBranch> branches = parseMindMapBranches(text, centralIdea);

        if (centralIdea.isBlank()) {
            centralIdea = safeTr(tr, "subjects.ai.mode.mindMap", "Mapa mental");
        }

        Pane canvas = new Pane();
        canvas.setPrefSize(980, 690);
        canvas.setMinSize(980, 690);
        canvas.setStyle("-fx-background-color: transparent;");

        double centerX = 490;
        double centerY = 345;

        double centerWidth = 260;
        double centerHeight = 90;

        StackPane centralNode = createMindMapBox(
                shortenText(centralIdea, 80),
                centralIdea,
                centerWidth,
                centerHeight,
                true,
                false
        );

        centralNode.setLayoutX(centerX - centerWidth / 2);
        centralNode.setLayoutY(centerY - centerHeight / 2);
        canvas.getChildren().add(centralNode);

        List<Position> branchPositions = List.of(
                new Position(490, 145),  // arriba
                new Position(760, 250),  // derecha arriba
                new Position(760, 470),  // derecha abajo
                new Position(490, 565),  // abajo
                new Position(220, 470),  // izquierda abajo
                new Position(220, 250)   // izquierda arriba
        );

        int maxBranches = Math.min(branches.size(), branchPositions.size());

        for (int i = 0; i < maxBranches; i++) {
            MindMapBranch branch = branches.get(i);
            Position branchPos = branchPositions.get(i);

            drawBranchWithItems(
                    canvas,
                    centerX,
                    centerY,
                    centerWidth,
                    centerHeight,
                    branchPos,
                    branch
            );
        }

        return canvas;
    }

    private record Position(double x, double y) {
    }

    private static void drawBranchWithItems(
            Pane canvas,
            double centerX,
            double centerY,
            double centerWidth,
            double centerHeight,
            Position branchPos,
            MindMapBranch branch
    ) {
        double branchWidth = 220;
        double branchHeight = 76;

        String branchTitle = branch == null || branch.title() == null || branch.title().isBlank()
                ? "Rama"
                : branch.title().trim();

        String branchFullText = buildBranchFullText(branch);

        StackPane branchNode = createMindMapBox(
                shortenText(branchTitle, 58),
                branchFullText,
                branchWidth,
                branchHeight,
                false,
                false
        );

        branchNode.setLayoutX(branchPos.x() - branchWidth / 2);
        branchNode.setLayoutY(branchPos.y() - branchHeight / 2);

        Line centerLine = createConnection(
                centerX,
                centerY,
                centerWidth,
                centerHeight,
                branchPos.x(),
                branchPos.y(),
                branchWidth,
                branchHeight
        );

        canvas.getChildren().add(centerLine);
        centerLine.toBack();

        canvas.getChildren().add(branchNode);

        List<String> items = branch == null || branch.items() == null
                ? List.of()
                : branch.items();

        int maxItems = Math.min(items.size(), 2);

        if (maxItems == 0) {
            return;
        }

        List<Position> itemPositions = calculateItemPositions(branchPos, centerX, centerY, maxItems);

        double itemWidth = 190;
        double itemHeight = 58;

        for (int i = 0; i < maxItems; i++) {
            String fullItemText = items.get(i);
            String visibleItemText = shortenText(fullItemText, 48);
            Position itemPos = itemPositions.get(i);

            StackPane itemNode = createMindMapBox(
                    visibleItemText,
                    fullItemText,
                    itemWidth,
                    itemHeight,
                    false,
                    true
            );

            itemNode.setLayoutX(itemPos.x() - itemWidth / 2);
            itemNode.setLayoutY(itemPos.y() - itemHeight / 2);

            Line itemLine = createConnection(
                    branchPos.x(),
                    branchPos.y(),
                    branchWidth,
                    branchHeight,
                    itemPos.x(),
                    itemPos.y(),
                    itemWidth,
                    itemHeight
            );

            canvas.getChildren().add(itemLine);
            itemLine.toBack();

            canvas.getChildren().add(itemNode);
        }
    }

    private static List<Position> calculateItemPositions(
            Position branchPos,
            double centerX,
            double centerY,
            int count
    ) {
        List<Position> positions = new ArrayList<>();

        double dx = branchPos.x() - centerX;
        double dy = branchPos.y() - centerY;

        double length = Math.sqrt(dx * dx + dy * dy);

        if (length == 0) {
            length = 1;
        }

        double ux = dx / length;
        double uy = dy / length;

        double px = -uy;
        double py = ux;

        double distanceFromBranch = 135;
        double separation = 220;

        for (int i = 0; i < count; i++) {
            double offset = (i - (count - 1) / 2.0) * separation;

            double x = branchPos.x() + ux * distanceFromBranch + px * offset;
            double y = branchPos.y() + uy * distanceFromBranch + py * offset;

            x = clamp(x, 120, 1080);
            y = clamp(y, 70, 760);

            positions.add(new Position(x, y));
        }

        return positions;
    }

    private static double clamp(double value, double min, double max) {
        if (value < min) {
            return min;
        }

        if (value > max) {
            return max;
        }

        return value;
    }

    private static StackPane createMindMapBox(
            String visibleText,
            String fullText,
            double width,
            double height,
            boolean central,
            boolean small
    ) {
        Label label = new Label(visibleText == null ? "" : visibleText);
        label.setWrapText(true);
        label.setAlignment(Pos.CENTER);
        label.setMaxWidth(width - 24);

        if (central) {
            label.setStyle("""
                    -fx-font-size: 14px;
                    -fx-font-weight: bold;
                    -fx-text-fill: #111827;
                    -fx-line-spacing: 3px;
                    """);
        } else if (small) {
            label.setStyle("""
                    -fx-font-size: 10.5px;
                    -fx-text-fill: #111827;
                    -fx-font-weight: bold;
                    -fx-line-spacing: 2px;
                    """);
        } else {
            label.setStyle("""
                    -fx-font-size: 11.5px;
                    -fx-text-fill: #111827;
                    -fx-font-weight: bold;
                    -fx-line-spacing: 2px;
                    """);
        }

        StackPane box = new StackPane(label);
        box.setAlignment(Pos.CENTER);
        box.setPrefSize(width, height);
        box.setMinSize(width, height);
        box.setMaxSize(width, height);

        if (central) {
            box.setStyle("""
                    -fx-background-color: #e5e7eb;
                    -fx-background-radius: 12;
                    -fx-border-color: #4b5563;
                    -fx-border-width: 2;
                    -fx-border-radius: 12;
                    -fx-padding: 10;
                    -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 10, 0, 0, 2);
                    """);
        } else {
            box.setStyle("""
                    -fx-background-color: #f8fafc;
                    -fx-background-radius: 10;
                    -fx-border-color: #4b5563;
                    -fx-border-width: 2;
                    -fx-border-radius: 10;
                    -fx-padding: 10;
                    """);
        }

        box.setOnMouseClicked(event -> {
            event.consume();
            mostrarTextoCompleto(
                    central ? "Idea central" : "Detalle",
                    fullText == null || fullText.isBlank() ? visibleText : fullText,
                    box
            );
        });

        return box;
    }

    private static String buildBranchFullText(MindMapBranch branch) {
        if (branch == null) {
            return "";
        }

        StringBuilder builder = new StringBuilder();

        if (branch.title() != null && !branch.title().isBlank()) {
            builder.append(branch.title().trim());
        }

        if (branch.items() != null && !branch.items().isEmpty()) {
            for (String item : branch.items()) {
                if (item == null || item.isBlank()) {
                    continue;
                }

                if (!builder.isEmpty()) {
                    builder.append("\n");
                }

                builder.append("• ").append(item.trim());
            }
        }

        return builder.toString().trim();
    }

    private static void mostrarTextoCompleto(String titulo, String contenido, Node ownerNode) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(titulo);

        TextArea area = new TextArea(contenido == null ? "" : contenido);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefWidth(560);
        area.setPrefHeight(300);

        alert.getDialogPane().setContent(area);

        if (ownerNode != null && ownerNode.getScene() != null) {
            alert.initOwner(ownerNode.getScene().getWindow());
        }

        alert.showAndWait();
    }

    private static Line createConnection(
            double fromCenterX,
            double fromCenterY,
            double fromWidth,
            double fromHeight,
            double toCenterX,
            double toCenterY,
            double toWidth,
            double toHeight
    ) {
        Point2D start = getEdgePoint(
                fromCenterX,
                fromCenterY,
                fromWidth,
                fromHeight,
                toCenterX,
                toCenterY
        );

        Point2D end = getEdgePoint(
                toCenterX,
                toCenterY,
                toWidth,
                toHeight,
                fromCenterX,
                fromCenterY
        );

        Line line = new Line(start.getX(), start.getY(), end.getX(), end.getY());
        line.setStrokeWidth(2.2);
        line.setStyle("""
            -fx-stroke: #94a3b8;
            -fx-opacity: 0.85;
            """);
        line.setMouseTransparent(true);

        return line;
    }
    private static Point2D getEdgePoint(
            double centerX,
            double centerY,
            double width,
            double height,
            double targetX,
            double targetY
    ) {
        double dx = targetX - centerX;
        double dy = targetY - centerY;

        double halfWidth = width / 2.0;
        double halfHeight = height / 2.0;

        if (dx == 0 && dy == 0) {
            return new Point2D(centerX, centerY);
        }

        double scaleX = dx == 0 ? Double.POSITIVE_INFINITY : halfWidth / Math.abs(dx);
        double scaleY = dy == 0 ? Double.POSITIVE_INFINITY : halfHeight / Math.abs(dy);
        double scale = Math.min(scaleX, scaleY);

        return new Point2D(
                centerX + dx * scale,
                centerY + dy * scale
        );
    }

    private static String shortenText(String text, int max) {
        if (text == null) {
            return "";
        }

        String value = text.trim();

        if (value.length() <= max) {
            return value;
        }

        return value.substring(0, max).trim() + "...";
    }

    private static Node buildFlashcards(String text, Function<String, String> tr) {
        VBox root = rootBox();

        Label mainTitle = sectionTitle(safeTr(tr, "subjects.ai.mode.flashcards", "Tarjetas didácticas"));
        root.getChildren().add(mainTitle);

        FlowPane cardsPane = new FlowPane();
        cardsPane.setHgap(14);
        cardsPane.setVgap(14);

        List<String> cards = splitByKeyword(text, "tarjeta", "card", "karte", "lernkarte");

        if (cards.isEmpty()) {
            cards = splitBlocks(text);
        }

        int number = 1;

        for (String cardText : cards) {
            VBox card = createCard("Tarjeta " + number, cleanMarkdown(cardText));
            card.setPrefWidth(300);
            card.setMinHeight(170);
            cardsPane.getChildren().add(card);
            number++;
        }

        root.getChildren().add(cardsPane);
        return root;
    }

    private static Node buildQuiz(String text, Function<String, String> tr) {
        VBox root = rootBox();

        Label mainTitle = sectionTitle(safeTr(tr, "subjects.ai.mode.quiz", "Cuestionario"));
        root.getChildren().add(mainTitle);

        List<String> questions = splitByKeyword(text, "pregunta", "question", "frage");

        if (questions.isEmpty()) {
            questions = splitBlocks(text);
        }

        int number = 1;

        for (String question : questions) {
            root.getChildren().add(createCard("Pregunta " + number, cleanMarkdown(question)));
            number++;
        }

        return root;
    }

    private static VBox rootBox() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(8));
        root.setFillWidth(true);
        return root;
    }

    private static VBox createCard(String title, String body) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(16));
        card.setFillWidth(true);
        card.setStyle(cardStyle());

        Label titleLabel = createLabel(title, titleStyle());
        Label bodyLabel = createLabel(body, bodyStyle());

        VBox.setVgrow(bodyLabel, Priority.ALWAYS);
        card.getChildren().addAll(titleLabel, bodyLabel);

        return card;
    }

    private static Label sectionTitle(String text) {
        return createLabel(
                text,
                """
                -fx-font-size: 20px;
                -fx-font-weight: bold;
                -fx-text-fill: #111827;
                -fx-padding: 0 0 6 0;
                """
        );
    }

    private static Label createLabel(String text, String style) {
        Label label = new Label(text == null ? "" : text);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setStyle(style);
        return label;
    }

    private static String extractSummaryTitle(String text) {
        List<String> lines = nonEmptyLines(text);

        if (lines.isEmpty()) {
            return "Resumen";
        }

        String firstLine = lines.getFirst();

        if (firstLine.length() > 90) {
            return "Resumen";
        }

        String lower = firstLine.toLowerCase(Locale.ROOT);

        if (lower.startsWith("título")
                || lower.startsWith("titulo")
                || lower.startsWith("resumen")
                || lower.startsWith("summary")
                || lower.startsWith("zusammenfassung")) {

            int colonIndex = firstLine.indexOf(':');

            if (colonIndex >= 0 && colonIndex + 1 < firstLine.length()) {
                return firstLine.substring(colonIndex + 1).trim();
            }

            return firstLine;
        }

        return "Resumen";
    }

    private static String cleanSummaryBody(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        StringBuilder builder = new StringBuilder();

        for (String line : toLines(text)) {
            String cleanLine = cleanVisualLine(line);

            if (cleanLine.isBlank()) {
                if (!builder.isEmpty()) {
                    builder.append("\n\n");
                }
                continue;
            }

            if (!builder.isEmpty() && builder.charAt(builder.length() - 1) != '\n') {
                builder.append('\n');
            }

            builder.append(cleanLine);
        }

        return builder.toString().trim();
    }

    private record MindMapBranch(String title, List<String> items) {
    }

    private static String extractMindMapCentralIdea(String text) {
        List<String> lines = nonEmptyLines(text);

        for (String line : lines) {
            String clean = cleanVisualLine(line);

            if (clean.isBlank() || isGenericMindMapIntro(clean)) {
                continue;
            }

            String lower = clean.toLowerCase(Locale.ROOT);

            if (lower.startsWith("idea central")
                    || lower.startsWith("tema central")
                    || lower.startsWith("central idea")
                    || lower.startsWith("zentrale idee")) {
                return cleanKnownPrefix(clean);
            }

            if (lower.startsWith("mapa mental")
                    || lower.startsWith("mind map")
                    || lower.startsWith("mindmap")) {
                continue;
            }

            return cleanKnownPrefix(clean);
        }

        return "";
    }

    private static List<MindMapBranch> parseMindMapBranches(String text, String centralIdea) {
        List<MindMapBranch> branches = new ArrayList<>();
        List<String> currentItems = new ArrayList<>();

        String currentTitle = "";
        boolean centralSkipped = false;

        for (String rawLine : nonEmptyLines(text)) {
            String line = cleanVisualLine(rawLine);

            if (line.isBlank() || isGenericMindMapIntro(line)) {
                continue;
            }

            String lower = line.toLowerCase(Locale.ROOT);

            boolean isCentralLine = lower.startsWith("idea central")
                    || lower.startsWith("tema central")
                    || lower.startsWith("central idea")
                    || lower.startsWith("zentrale idee")
                    || (!centralIdea.isBlank() && cleanKnownPrefix(line).equalsIgnoreCase(centralIdea));

            if (!centralSkipped && isCentralLine) {
                centralSkipped = true;
                continue;
            }

            if (!centralSkipped) {
                centralSkipped = true;
                continue;
            }

            if (looksLikeBranchTitle(line)) {
                if (!currentTitle.isBlank()) {
                    branches.add(new MindMapBranch(currentTitle, new ArrayList<>(currentItems)));
                    currentItems.clear();
                }

                currentTitle = normalizeBranchTitle(line);
                continue;
            }

            String item = normalizeBranchItem(line);

            if (currentTitle.isBlank()) {
                currentTitle = item;
            } else if (!item.isBlank() && !item.equalsIgnoreCase(currentTitle)) {
                currentItems.add(item);
            }
        }

        if (!currentTitle.isBlank()) {
            branches.add(new MindMapBranch(currentTitle, new ArrayList<>(currentItems)));
        }

        if (branches.isEmpty()) {
            return fallbackMindMapBranches(text);
        }

        return branches;
    }

    private static List<MindMapBranch> fallbackMindMapBranches(String text) {
        List<MindMapBranch> branches = new ArrayList<>();
        List<String> lines = nonEmptyLines(text);

        String title = "";
        List<String> items = new ArrayList<>();

        for (String line : lines) {
            String clean = cleanVisualLine(line);

            if (clean.isBlank() || isGenericMindMapIntro(clean)) {
                continue;
            }

            if (title.isBlank()) {
                title = clean;
            } else {
                items.add(clean);
            }

            if (items.size() >= 5) {
                branches.add(new MindMapBranch(title, new ArrayList<>(items)));
                title = "";
                items.clear();
            }
        }

        if (!title.isBlank()) {
            branches.add(new MindMapBranch(title, new ArrayList<>(items)));
        }

        return branches;
    }

    private static boolean isGenericMindMapIntro(String line) {
        if (line == null || line.isBlank()) {
            return true;
        }

        String lower = line.trim().toLowerCase(Locale.ROOT);

        return lower.startsWith("aquí tienes")
                || lower.startsWith("aqui tienes")
                || lower.startsWith("here is")
                || lower.startsWith("hier ist")
                || lower.startsWith("basado en")
                || lower.startsWith("based on")
                || lower.startsWith("auf basis");
    }

    private static boolean looksLikeBranchTitle(String line) {
        if (line == null || line.isBlank()) {
            return false;
        }

        String clean = cleanVisualLine(line);
        String lower = clean.toLowerCase(Locale.ROOT);

        if (lower.startsWith("rama")
                || lower.startsWith("branch")
                || lower.startsWith("zweig")
                || lower.startsWith("ast")) {
            return true;
        }

        if (clean.endsWith(":")) {
            return true;
        }

        if (startsWithNumber(clean) && clean.length() <= 90) {
            return true;
        }

        return clean.length() <= 70
                && !clean.endsWith(".")
                && !clean.endsWith("?")
                && !clean.endsWith("!")
                && !lower.startsWith("qué ")
                && !lower.startsWith("que ")
                && !lower.startsWith("cómo ")
                && !lower.startsWith("como ")
                && !lower.startsWith("por qué ")
                && !lower.startsWith("porque ");
    }

    private static String normalizeBranchTitle(String line) {
        String clean = cleanKnownPrefix(line);
        clean = removeLeadingNumberPrefix(clean);

        if (clean.endsWith(":")) {
            clean = clean.substring(0, clean.length() - 1).trim();
        }

        return clean.isBlank() ? "Rama" : clean;
    }

    private static String normalizeBranchItem(String line) {
        String clean = cleanVisualLine(line);
        clean = removeLeadingNumberPrefix(clean);

        while (!clean.isBlank()) {
            char first = clean.charAt(0);

            if (first == '-' || first == '•' || first == '*') {
                clean = clean.substring(1).trim();
            } else {
                break;
            }
        }

        return clean;
    }

    private static String removeLeadingNumberPrefix(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        String value = text.trim();
        int index = 0;

        while (index < value.length() && Character.isDigit(value.charAt(index))) {
            index++;
        }

        if (index > 0 && index < value.length()) {
            char separator = value.charAt(index);

            if (separator == '.' || separator == ')' || separator == '-' || separator == ':') {
                return value.substring(index + 1).trim();
            }
        }

        return value;
    }

    private static List<String> splitBlocks(String text) {
        List<String> blocks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String line : toLines(text)) {
            if (line.trim().isEmpty()) {
                if (!current.isEmpty()) {
                    blocks.add(current.toString().trim());
                    current.setLength(0);
                }
            } else {
                current.append(line).append('\n');
            }
        }

        if (!current.isEmpty()) {
            blocks.add(current.toString().trim());
        }

        return blocks;
    }

    private static List<String> splitByKeyword(String text, String... keywords) {
        List<String> blocks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String line : toLines(text)) {
            String normalized = cleanMarkdown(line).trim().toLowerCase(Locale.ROOT);

            boolean startsNew = false;

            for (String keyword : keywords) {
                if (keyword != null && normalized.startsWith(keyword.toLowerCase(Locale.ROOT))) {
                    startsNew = true;
                    break;
                }
            }

            if (startsNew && !current.isEmpty()) {
                blocks.add(current.toString().trim());
                current.setLength(0);
            }

            current.append(line).append('\n');
        }

        if (!current.isEmpty()) {
            blocks.add(current.toString().trim());
        }

        return blocks;
    }

    private static List<String> nonEmptyLines(String text) {
        List<String> lines = new ArrayList<>();

        for (String line : toLines(text)) {
            String cleaned = cleanVisualLine(line);

            if (!cleaned.isBlank()) {
                lines.add(cleaned);
            }
        }

        return lines;
    }

    private static List<String> toLines(String text) {
        List<String> lines = new ArrayList<>();

        if (text == null || text.isEmpty()) {
            return lines;
        }

        StringBuilder current = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);

            if (ch == '\n') {
                lines.add(current.toString());
                current.setLength(0);
            } else if (ch != '\r') {
                current.append(ch);
            }
        }

        lines.add(current.toString());
        return lines;
    }

    private static String cleanVisualLine(String line) {
        if (line == null) {
            return "";
        }

        String value = cleanMarkdown(line);

        while (!value.isEmpty()) {
            char first = value.charAt(0);

            if (first == '-' || first == '•' || first == '*' || first == '#') {
                value = value.substring(1).trim();
            } else {
                break;
            }
        }

        return value.trim();
    }

    private static String cleanKnownPrefix(String line) {
        if (line == null || line.isBlank()) {
            return "";
        }

        String value = cleanVisualLine(line);
        int colonIndex = value.indexOf(':');

        if (colonIndex >= 0 && colonIndex + 1 < value.length()) {
            return value.substring(colonIndex + 1).trim();
        }

        return value;
    }

    private static String cleanMarkdown(String text) {
        if (text == null) {
            return "";
        }

        return text
                .replace("**", "")
                .replace("__", "")
                .replace("###", "")
                .replace("##", "")
                .replace("#", "")
                .replace("`", "")
                .replace("*   ", "- ")
                .replace("* ", "- ")
                .trim();
    }

    private static String normalizarTextoVisible(String text) {
        if (text == null) {
            return "";
        }

        return text
                .replace("guion de resumen de audio", "resumen generado")
                .replace("guión de resumen de audio", "resumen generado")
                .replace("Guion de resumen de audio", "Resumen generado")
                .replace("Guión de resumen de audio", "Resumen generado")
                .replace("resumen de audio", "resumen")
                .replace("Resumen de audio", "Resumen")
                .trim();
    }

    private static boolean startsWithNumber(String line) {
        if (line == null || line.isBlank()) {
            return false;
        }

        char first = line.trim().charAt(0);
        return Character.isDigit(first);
    }

    private static String safeTr(Function<String, String> tr, String key, String fallback) {
        if (tr == null || key == null || key.isBlank()) {
            return fallback;
        }

        try {
            String value = tr.apply(key);

            if (value == null || value.isBlank()) {
                return fallback;
            }

            if (value.equals(key)) {
                return fallback;
            }

            return value;

        } catch (Exception ex) {
            return fallback;
        }
    }

    private static String cardStyle() {
        return """
                -fx-background-color: white;
                -fx-background-radius: 18;
                -fx-border-color: #e5e7eb;
                -fx-border-radius: 18;
                -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 14, 0, 0, 4);
                """;
    }

    private static String titleStyle() {
        return """
                -fx-font-size: 15px;
                -fx-font-weight: bold;
                -fx-text-fill: #111827;
                """;
    }

    private static String bodyStyle() {
        return """
                -fx-font-size: 13px;
                -fx-text-fill: #374151;
                -fx-line-spacing: 4px;
                """;
    }
}