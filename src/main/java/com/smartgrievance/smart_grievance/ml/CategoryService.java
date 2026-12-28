
package com.smartgrievance.smart_grievance.ml;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import java.io.InputStream;
import java.nio.file.StandardCopyOption;

import org.springframework.stereotype.Service;
import org.tribuo.Example;
import org.tribuo.Model;
import org.tribuo.Prediction;
import org.tribuo.classification.Label;
import org.tribuo.classification.LabelFactory;
import org.tribuo.data.columnar.FieldProcessor;
import org.tribuo.data.columnar.RowProcessor;
import org.tribuo.data.columnar.processors.field.TextFieldProcessor;
import org.tribuo.data.columnar.processors.response.FieldResponseProcessor;
import org.tribuo.data.text.impl.TokenPipeline;
import org.tribuo.util.tokens.impl.BreakIteratorTokenizer;

@Service
public class CategoryService {

    private final Model<Label> model;
    private final RowProcessor<Label> rowProcessor;

    /*
     * Keyword rules are checked in order.
     * The first matching category wins.
     */
    private final Map<String, String[]> categoryRules =
            new LinkedHashMap<>();

    public CategoryService() throws Exception {

       ClassPathResource resource =
    new ClassPathResource("ml/category-model-candidate.tribuo");

Path tempModel = Files.createTempFile("category-model-", ".tribuo");

try (InputStream input = resource.getInputStream()) {
    Files.copy(input, tempModel, StandardCopyOption.REPLACE_EXISTING);
}

Model<?> loadedModel = Model.deserializeFromFile(tempModel);
model = loadedModel.castModel(Label.class);

tempModel.toFile().deleteOnExit();

        TokenPipeline textPipeline = new TokenPipeline(
                new BreakIteratorTokenizer(Locale.US),
                2,
                true);

        ArrayList<FieldProcessor> fieldProcessors =
                new ArrayList<>();

        fieldProcessors.add(
                new TextFieldProcessor(
                        "grievance_text",
                        textPipeline));

        FieldResponseProcessor<Label> responseProcessor =
                new FieldResponseProcessor<>(
                        "category",
                        "UNKNOWN",
                        new LabelFactory());

        rowProcessor = new RowProcessor.Builder<Label>()
                .setFieldProcessors(fieldProcessors)
                .build(responseProcessor);

        initializeCategoryRules();
    }

    private void initializeCategoryRules() {

        // Immediate physical hazards and public safety
        categoryRules.put("PUBLIC_SAFETY", new String[]{
                "open manhole", "missing manhole cover",
                "exposed live wire", "live electrical wire",
                "electric shock", "dangerous public area",
                "unsafe public place", "public safety",
                "safety hazard", "crime risk",
                "dangerous location", "fallen tree",
                "fallen branch", "tree branch blocking road",
                "dangerous road condition"
        });

        // Accessibility
        categoryRules.put("DISABILITY_ACCESS", new String[]{
                "wheelchair", "disabled access",
                "accessible entrance", "barrier free",
                "barrier-free", "accessibility ramp",
                "tactile path", "tactile paving",
                "accessible toilet", "blocked wheelchair ramp",
                "no wheelchair access", "inaccessible footpath"
        });

        // Electricity
        categoryRules.put("ELECTRICITY", new String[]{
                "electrical wire", "electric wire",
                "power cable", "electric cable",
                "electrical fault", "power failure",
                "power outage", "transformer",
                "voltage fluctuation", "electricity supply",
                "electricity problem", "power cut",
                "electric pole damage"
        });

        // Water supply and leakage
        categoryRules.put("WATER", new String[]{
                "drinking water", "water supply",
                "water shortage", "water leakage",
                "water leak", "leaking pipe",
                "low water pressure", "dirty water",
                "contaminated water", "water pipeline",
                "water pipe", "overflowing water tank",
                "water wastage", "water quality",
                "water not coming"
        });

        // Drainage and sanitation
        categoryRules.put("DRAINAGE", new String[]{
                "blocked drain", "blocked drainage",
                "drain overflow", "drainage problem",
                "sewer blockage", "sewage overflow",
                "clogged drain", "open drain",
                "stagnant water", "mosquito breeding",
                "waterlogging", "water logging",
                "sewage leak", "foul-smelling drain",
                "drain blocked", "drain blockage",
                "storm drain", "drain water"
        });

        // Garbage and waste management
        categoryRules.put("WASTE", new String[]{
                "garbage", "garbage collection",
                "uncollected garbage", "garbage bin",
                "garbage waste", "waste collection",
                "solid waste", "dumped waste",
                "dumped garbage", "garbage dumping",
                "dumping garbage", "garbage dump",
                "household garbage", "trash", "litter",
                "overflowing garbage bin",
                "missed garbage collection",
                "irregular garbage collection",
                "uncollected waste", "illegal dumping",
                "construction debris", "burning waste",
                "waste dumped in vacant plot"
        });

        // Street lighting
        categoryRules.put("STREETLIGHT", new String[]{
                "streetlight", "street light",
                "street lamp", "lamp post",
                "lamp not working", "road light",
                "light pole", "dark street",
                "street light not working",
                "broken street light",
                "streetlights not working"
        });

        // Traffic, parking and road-user problems
        categoryRules.put("TRAFFIC", new String[]{
                "traffic signal", "traffic congestion",
                "traffic jam", "signal timing",
                "signal malfunction", "illegal parking",
                "wrong parking", "parking issue",
                "parking problem", "vehicle congestion",
                "vehicle blocking gate", "car blocking my gate",
                "vehicle parked on footpath",
                "parking on footpath", "road rage",
                "aggressive driving", "dangerous driving",
                "traffic sign damaged",
                "pedestrian crossing blocked",
                "reckless driving", "blocking my gate"
        });

        // Road condition and pedestrian infrastructure
        categoryRules.put("ROAD", new String[]{
                "pothole", "damaged road", "broken road",
                "road damage", "road surface", "road crack",
                "cracked road", "damaged pavement",
                "broken pavement", "asphalt",
                "broken footpath", "damaged footpath",
                "cracked pavement", "broken sidewalk",
                "damaged sidewalk", "uneven footpath",
                "damaged road divider", "road erosion"
        });

        // Public transport
        categoryRules.put("PUBLIC_TRANSPORT", new String[]{
                "bus service", "bus stop", "bus route",
                "bus frequency", "public bus", "bus shelter",
                "public transport", "bus not arriving",
                "inadequate bus service"
        });

        // Public toilets
        categoryRules.put("PUBLIC_TOILETS", new String[]{
                "public toilet", "public restroom",
                "community toilet", "toilet cleanliness",
                "toilet maintenance", "restroom hygiene",
                "dirty public toilet", "broken public toilet"
        });

        // Parks and public amenities
        categoryRules.put("PARKS", new String[]{
                "public park", "local park",
                "park maintenance", "park bench",
                "playground", "park equipment",
                "children's play equipment",
                "broken park bench", "damaged playground",
                "unsafe public park"
        });

        // Animals
        categoryRules.put("ANIMAL_CONTROL", new String[]{
                "stray dog", "stray dogs", "stray animal",
                "stray animals", "stray cattle",
                "animal nuisance", "dog bite",
                "aggressive dog", "animal control",
                "injured stray animal", "animal blocking road"
        });

        // Healthcare facilities and public health services
        categoryRules.put("HEALTHCARE", new String[]{
                "government hospital",
                "government health centre",
                "government health center",
                "public clinic", "health centre",
                "health center", "medical facility",
                "doctor availability", "medicine shortage"
        });

        // Education
        categoryRules.put("EDUCATION", new String[]{
                "government school", "school classroom",
                "classroom", "teacher", "students",
                "college facility", "school building",
                "learning facility", "education service"
        });

        // Housing and residential property
        categoryRules.put("HOUSING", new String[]{
                "residential building", "housing problem",
                "housing unit", "apartment issue",
                "tenant complaint", "rental housing",
                "unsafe residence", "residential property"
        });

        // Environment and pollution
        categoryRules.put("ENVIRONMENT", new String[]{
                "air pollution", "water pollution",
                "noise pollution", "pollution complaint",
                "smoke pollution", "environmental damage",
                "dust pollution", "noise disturbance",
                "late night noise", "construction noise",
                "construction dust", "burning garbage"
        });

        // Government and municipal services
        categoryRules.put("GOVERNMENT_SERVICES", new String[]{
                "government service", "municipal service",
                "birth certificate", "property tax",
                "government office", "government document",
                "civic service", "municipal office",
                "certificate service"
        });
    }

    /*
     * Normalize text before keyword matching.
     */
    private String normalize(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    /*
     * Find a category using the predefined keyword rules.
     * Returns null if no rule matches.
     */
    private String findRuleCategory(String text) {

        for (Map.Entry<String, String[]> entry
                : categoryRules.entrySet()) {

            if (containsAny(text, entry.getValue())) {
                return entry.getKey();
            }
        }

        return null;
    }

    public String predictCategory(String grievanceText) {

        if (grievanceText == null
                || grievanceText.isBlank()) {
            return "OTHER";
        }

        String text = normalize(grievanceText);

        // First try predefined rules.
        String ruleCategory = findRuleCategory(text);

        if (ruleCategory != null) {
            return ruleCategory;
        }

        // Fall back to the existing trained Tribuo model.
        try {
            Map<String, String> row = new java.util.HashMap<>();
            row.put("grievance_text", grievanceText);

            Optional<Example<Label>> example =
                    rowProcessor.generateExample(row, false);

            if (example.isEmpty()) {
                return "OTHER";
            }

            Prediction<Label> prediction =
                    model.predict(example.get());

            String predicted = prediction
                    .getOutput()
                    .getLabel();

            if (predicted == null
                    || predicted.isBlank()
                    || predicted.equalsIgnoreCase("UNKNOWN")) {
                return "OTHER";
            }

            return predicted;

        } catch (Exception e) {
            return "OTHER";
        }
    }

    /*
     * Explanation based on the same keyword rules
     * used by predictCategory().
     */
    public String explainCategory(String grievanceText) {

        if (grievanceText == null
                || grievanceText.isBlank()) {
            return "No grievance text was provided.";
        }

        String text = normalize(grievanceText);
        String category = findRuleCategory(text);

        if (category != null) {
            return getRuleExplanation(category);
        }

        return "No predefined category keyword matched. "
                + "The trained Tribuo machine-learning model "
                + "was used to predict the category. "
                + "Please verify the prediction.";
    }

    private String getRuleExplanation(String category) {

        switch (category) {
            case "PUBLIC_SAFETY":
                return "A public hazard or safety-related term "
                        + "was detected.";

            case "DISABILITY_ACCESS":
                return "Accessibility-related terms were detected.";

            case "ELECTRICITY":
                return "Electricity supply, wiring, or electrical "
                        + "fault-related terms were detected.";

            case "WATER":
                return "Water supply, leakage, shortage, or "
                        + "water-quality terms were detected.";

            case "DRAINAGE":
                return "Drainage, sewage, stagnant water, or "
                        + "blocked-drain terms were detected.";

            case "WASTE":
                return "Garbage collection, waste disposal, "
                        + "or illegal-dumping terms were detected.";

            case "STREETLIGHT":
                return "Streetlight or public lighting "
                        + "problem-related terms were detected.";

            case "TRAFFIC":
                return "Traffic, parking, driving, or "
                        + "road-user safety terms were detected.";

            case "ROAD":
                return "Road surface, pothole, pavement, "
                        + "or footpath damage terms were detected.";

            case "PUBLIC_TRANSPORT":
                return "Public transport, bus service, "
                        + "or bus-stop terms were detected.";

            case "PUBLIC_TOILETS":
                return "Public toilet, restroom, or "
                        + "sanitation-facility terms were detected.";

            case "PARKS":
                return "Public park, playground, or "
                        + "recreational-facility terms were detected.";

            case "ANIMAL_CONTROL":
                return "Stray animal, animal injury, "
                        + "or animal-control terms were detected.";

            case "HEALTHCARE":
                return "Healthcare facility or public "
                        + "health-service terms were detected.";

            case "EDUCATION":
                return "School, college, or education "
                        + "facility-related terms were detected.";

            case "HOUSING":
                return "Housing or residential-property "
                        + "terms were detected.";

            case "ENVIRONMENT":
                return "Pollution, noise, smoke, dust, "
                        + "or environmental terms were detected.";

            case "GOVERNMENT_SERVICES":
                return "Government or municipal service "
                        + "terms were detected.";

            default:
                return "A predefined category rule matched.";
        }
    }

    private boolean containsAny(
            String text,
            String... keywords) {

        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }

        return false;
    }
}
