package pl.empik.catalog.seeder;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import pl.empik.catalog.entity.AttributeDataType;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogDataSeeder implements ApplicationRunner {

    private static final int BATCH_SIZE = 5000;
    private static final int TARGET_CATEGORIES_COUNT = 500;
    private static final short MAX_CATEGORY_DEPTH = 6;
    private static final int TARGET_ATTRIBUTES_COUNT = 300;
    private static final int PROGRESS_LOG_INTERVAL = 50_000;
    private static final int[] CATEGORY_FANOUT = {0, 0, 5, 4, 3, 2, 2};

    private static final List<String> ROOT_CATEGORIES = List.of(
            "Książki", "Muzyka", "Film", "Elektronika", "Gry", "Dom i Ogród", "Zabawki", "Sport"
    );

    private static final List<Attr> PREDEFINED_ATTRIBUTES = List.of(
            new Attr(1, "publisher", "Wydawnictwo", AttributeDataType.DICTIONARY, false),
            new Attr(2, "author", "Autor", AttributeDataType.DICTIONARY, true),
            new Attr(3, "brand", "Marka", AttributeDataType.DICTIONARY, false),
            new Attr(4, "color", "Kolor", AttributeDataType.DICTIONARY, true),
            new Attr(5, "language", "Język", AttributeDataType.DICTIONARY, false),
            new Attr(6, "pages", "Liczba stron", AttributeDataType.NUMBER, false),
            new Attr(7, "year", "Rok wydania", AttributeDataType.NUMBER, false),
            new Attr(8, "bestseller", "Bestseller", AttributeDataType.BOOLEAN, false),
            new Attr(9, "isbn", "ISBN", AttributeDataType.TEXT, false),
            new Attr(10, "material", "Materiał", AttributeDataType.DICTIONARY, true)
    );

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    @Value("${app.seeder.enabled:true}") private boolean enabled;
    @Value("${app.seeder.products-count:200000}") private int productsCount;
    @Value("${app.seeder.dictionary-values-count:50000}") private int dictCount;

    private record Cat(long id, String name, String path, short level, List<Long> ancestors) {}
    private record Attr(long id, String code, String name, AttributeDataType type, boolean multi) {}
    private record EffAttr(Attr attr, boolean required) {}

    @Override
    public void run(ApplicationArguments args) {
        Long count = jdbc.queryForObject(SeederSqlQueries.COUNT_CATEGORIES, Long.class);
        if (!enabled || (count != null && count > 0)) {
            return;
        }

        long t0 = System.currentTimeMillis();
        log.info("Seeding catalog data ({} products)...", productsCount);

        var categories = seedCategories();
        var attrs = seedAttributes();
        var effAttrs = seedCategoryAttributes(categories, attrs);
        var dictIdsByAttr = seedDictionary(attrs);
        seedProducts(categories, effAttrs, dictIdsByAttr);

        log.info("Seeding finished in {}s", (System.currentTimeMillis() - t0) / 1000);
    }

    private List<Cat> seedCategories() {
        var all = new ArrayList<Cat>(TARGET_CATEGORIES_COUNT);
        long id = 1;

        var levelNodes = new ArrayList<Cat>();
        for (String rootName : ROOT_CATEGORIES) {
            var cat = new Cat(id, rootName, "/" + id + "/", (short) 1, List.of(id));
            all.add(cat);
            levelNodes.add(cat);
            id++;
        }

        for (short lvl = 2; lvl <= MAX_CATEGORY_DEPTH && all.size() < TARGET_CATEGORIES_COUNT; lvl++) {
            var next = new ArrayList<Cat>();
            for (Cat parent : levelNodes) {
                for (int i = 1; i <= CATEGORY_FANOUT[lvl] && all.size() < TARGET_CATEGORIES_COUNT; i++) {
                    var ancestors = new ArrayList<>(parent.ancestors());
                    ancestors.add(id);
                    var cat = new Cat(id, parent.name() + " > Podkat " + lvl + "." + i, parent.path() + id + "/", lvl, ancestors);
                    all.add(cat);
                    next.add(cat);
                    id++;
                }
            }
            levelNodes = next;
        }

        batchInsert(SeederSqlQueries.INSERT_CATEGORY, all.stream().map(c -> new Object[]{
                c.id(), c.name(), "cat-" + c.id(),
                c.ancestors().size() > 1 ? c.ancestors().get(c.ancestors().size() - 2) : null,
                c.path(), c.level()
        }).toList());
        resetSeq("categories");
        return all;
    }

    private List<Attr> seedAttributes() {
        var all = new ArrayList<Attr>(TARGET_ATTRIBUTES_COUNT);
        all.addAll(PREDEFINED_ATTRIBUTES);

        AttributeDataType[] types = AttributeDataType.values();
        for (long i = PREDEFINED_ATTRIBUTES.size() + 1L; i <= TARGET_ATTRIBUTES_COUNT; i++) {
            var type = types[(int) (i % types.length)];
            boolean multivalued = (type == AttributeDataType.DICTIONARY || type == AttributeDataType.TEXT) && i % 4 == 0;
            all.add(new Attr(i, "attr_" + i, "Atrybut #" + i, type, multivalued));
        }

        batchInsert(SeederSqlQueries.INSERT_ATTRIBUTE, all.stream()
                .map(a -> new Object[]{a.id(), a.code(), a.name(), a.type().name(), a.multi()})
                .toList());
        resetSeq("attribute_definitions");
        return all;
    }

    private Map<Long, List<EffAttr>> seedCategoryAttributes(List<Cat> cats, List<Attr> attrs) {
        var rnd = ThreadLocalRandom.current();
        var direct = new HashMap<Long, Map<Long, EffAttr>>();
        var rows = new ArrayList<Object[]>();

        for (Cat cat : cats) {
            var map = new LinkedHashMap<Long, EffAttr>();
            int count = cat.level() == 1 ? 4 : rnd.nextInt(3, 6);
            for (int i = 0; i < count; i++) {
                Attr attr = (cat.level() == 1 && i < 5) ? attrs.get(i) : attrs.get(rnd.nextInt(attrs.size()));
                boolean required = rnd.nextDouble() < 0.30;
                if (map.putIfAbsent(attr.id(), new EffAttr(attr, required)) == null) {
                    rows.add(new Object[]{cat.id(), attr.id(), required});
                }
            }
            direct.put(cat.id(), map);
        }
        batchInsert(SeederSqlQueries.INSERT_CATEGORY_ATTRIBUTE, rows);

        var effective = new HashMap<Long, List<EffAttr>>();
        for (Cat cat : cats) {
            var merged = new LinkedHashMap<Long, EffAttr>();
            cat.ancestors().forEach(ancId -> direct.getOrDefault(ancId, Map.of()).values()
                    .forEach(ea -> merged.merge(ea.attr().id(), ea,
                            (a, b) -> new EffAttr(a.attr(), a.required() || b.required()))));
            effective.put(cat.id(), new ArrayList<>(merged.values()));
        }
        return effective;
    }

    private Map<Long, List<Long>> seedDictionary(List<Attr> attrs) {
        var dictAttrs = attrs.stream().filter(a -> a.type() == AttributeDataType.DICTIONARY).toList();
        var byAttr = new HashMap<Long, List<Long>>();
        var rows = new ArrayList<Object[]>(dictCount);

        for (long id = 1; id <= dictCount; id++) {
            Attr attr = dictAttrs.get((int) ((id <= 35_000 ? id % 5 : id) % dictAttrs.size()));
            String val = attr.name() + " - Pozycja " + id;
            rows.add(new Object[]{id, attr.id(), val, val.toLowerCase(Locale.ROOT)});
            byAttr.computeIfAbsent(attr.id(), k -> new ArrayList<>()).add(id);
        }
        batchInsert(SeederSqlQueries.INSERT_DICTIONARY_VALUE, rows);
        resetSeq("dictionary_values");
        return byAttr;
    }

    @SneakyThrows
    private void seedProducts(List<Cat> cats, Map<Long, List<EffAttr>> effAttrs, Map<Long, List<Long>> dictByAttr) {
        var rnd = ThreadLocalRandom.current();
        var deepCats = cats.stream().filter(c -> c.level() >= 4).toList();
        var pBatch = new ArrayList<Object[]>(BATCH_SIZE);
        var aBatch = new ArrayList<Object[]>(BATCH_SIZE * 22);
        var base = Instant.now().minus(180, ChronoUnit.DAYS);

        for (long pid = 1; pid <= productsCount; pid++) {
            Cat cat = deepCats.get(rnd.nextInt(deepCats.size()));
            boolean targetActive = rnd.nextDouble() < 0.75;
            int reqTotal = 0, reqFilled = 0;
            var json = new LinkedHashMap<String, Object>();

            for (EffAttr ea : effAttrs.getOrDefault(cat.id(), List.of())) {
                if (ea.required()) reqTotal++;
                boolean fill = ea.required() ? (targetActive || rnd.nextDouble() < 0.65) : (rnd.nextDouble() < 0.85);
                if (!fill) continue;
                if (ea.required()) reqFilled++;

                Attr attr = ea.attr();
                switch (attr.type()) {
                    case DICTIONARY -> {
                        var pool = dictByAttr.getOrDefault(attr.id(), List.of());
                        if (pool.isEmpty()) break;
                        int count = attr.multi() ? rnd.nextInt(1, 4) : 1;
                        var picked = IntStream.range(0, count)
                                .mapToObj(i -> pool.get(rnd.nextDouble() < 0.7
                                        ? rnd.nextInt(Math.max(1, pool.size() / 10))
                                        : rnd.nextInt(pool.size())))
                                .distinct()
                                .toList();

                        for (Long dvId : picked) {
                            aBatch.add(new Object[]{pid, attr.id(), dvId, null});
                        }

                        json.put(attr.code(), picked);
                    }
                    case NUMBER -> {
                        int val = rnd.nextInt(10, 1200);
                        aBatch.add(new Object[]{pid, attr.id(), null, String.valueOf(val)});
                        json.put(attr.code(), val);
                    }
                    case BOOLEAN -> {
                        boolean val = rnd.nextBoolean();
                        aBatch.add(new Object[]{pid, attr.id(), null, String.valueOf(val)});
                        json.put(attr.code(), val);
                    }
                    case TEXT -> {
                        String val = "Tekst " + pid + "-" + aBatch.size();
                        aBatch.add(new Object[]{pid, attr.id(), null, val});
                        json.put(attr.code(), attr.multi() ? List.of(val) : val);
                    }
                }
            }

            String status = (targetActive && reqFilled == reqTotal) ? "ACTIVE" : "DRAFT";
            var ts = Timestamp.from(base.plus(rnd.nextLong(0, 180L * 24 * 60), ChronoUnit.MINUTES));
            pBatch.add(new Object[]{
                    pid, String.format("590%010d", pid), "Produkt #" + pid + " (" + cat.name() + ")",
                    cat.id(), status, reqTotal, reqFilled, mapper.writeValueAsString(json), ts, ts
            });

            if (pBatch.size() >= BATCH_SIZE) {
                flush(pBatch, aBatch);
                if (pid % PROGRESS_LOG_INTERVAL == 0) {
                    log.info("Seeded {}/{} products...", pid, productsCount);
                }
            }
        }
        flush(pBatch, aBatch);
        resetSeq("products");
        jdbc.execute(SeederSqlQueries.ANALYZE_TABLES);
    }

    private void flush(List<Object[]> pBatch, List<Object[]> aBatch) {
        if (!pBatch.isEmpty()) {
            batchInsert(SeederSqlQueries.INSERT_PRODUCT, pBatch);
            pBatch.clear();
        }
        if (!aBatch.isEmpty()) {
            batchInsert(SeederSqlQueries.INSERT_PRODUCT_ATTRIBUTE, aBatch);
            aBatch.clear();
        }
    }

    private void batchInsert(String sql, List<Object[]> rows) {
        jdbc.batchUpdate(sql, rows, BATCH_SIZE, (ps, row) -> {
            for (int i = 0; i < row.length; i++) {
                ps.setObject(i + 1, row[i]);
            }
        });
    }

    private void resetSeq(String table) {
        jdbc.execute(SeederSqlQueries.resetSequence(table));
    }
}