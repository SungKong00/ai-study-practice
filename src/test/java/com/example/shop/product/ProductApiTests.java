package com.example.shop.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProductApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductRepository products;

    @BeforeEach
    void clearProducts() {
        products.deleteAll();
    }

    @Test
    void returnsEmptyListWhenNoProductsExist() throws Exception {
        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void registersProductAndReturnsItInTheList() throws Exception {
        long id = register("스터디 노트", 12000);

        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].name").value("스터디 노트"))
                .andExpect(jsonPath("$[0].price").value(12000));
    }

    @Test
    void acceptsFreeProductAndMaximumNameLengthWithoutTrimming() throws Exception {
        String name = " " + "가".repeat(98) + " ";
        register(name, 0);

        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value(name))
                .andExpect(jsonPath("$[0].price").value(0));
    }

    @Test
    void acceptsSingleCharacterNameAndMaximumLongPrice() throws Exception {
        register("가", Long.MAX_VALUE);

        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("가"))
                .andExpect(jsonPath("$[0].price").value(Long.MAX_VALUE));
    }

    @Test
    void listsProductsByUniqueAscendingId() throws Exception {
        long firstId = register("같은 이름", 2000);
        long secondId = register("같은 이름", 1000);
        assertThat(secondId).isGreaterThan(firstId);

        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(firstId))
                .andExpect(jsonPath("$[0].price").value(2000))
                .andExpect(jsonPath("$[1].id").value(secondId))
                .andExpect(jsonPath("$[1].price").value(1000));
    }

    @Test
    void sortsByPriceInBothDirectionsBreakingTiesByAscendingId() throws Exception {
        long first = register("첫 상품", 200);
        long cheap = register("저렴한 상품", 100);
        long third = register("세 번째 상품", 200);

        mvc.perform(get("/products?sort=price,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(cheap))
                .andExpect(jsonPath("$[1].id").value(first))
                .andExpect(jsonPath("$[2].id").value(third));
        mvc.perform(get("/products?sort=price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[1].id").value(third))
                .andExpect(jsonPath("$[2].id").value(cheap));
    }

    @Test
    void filtersByExactNameAndSortsAllMatches() throws Exception {
        long first = register("Note", 200);
        long cheap = register("Note", 100);
        long third = register("Note", 200);
        register("Notebook", 50);
        register("note", 50);
        long padded = register(" Note ", 50);
        register("Note ", 50);

        mvc.perform(get("/products").param("name", "Note"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[1].id").value(cheap))
                .andExpect(jsonPath("$[2].id").value(third));
        mvc.perform(get("/products").param("name", "Note").param("sort", "price,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(cheap))
                .andExpect(jsonPath("$[1].id").value(first))
                .andExpect(jsonPath("$[2].id").value(third));
        mvc.perform(get("/products").param("name", " Note "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(padded));
        mvc.perform(get("/products").param("name", "Not"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void filtersByMaxPriceIncludingEqualPrice() throws Exception {
        long under = register("저렴한 상품", 9900);
        long equal = register("상한 상품", 10000);
        long over = register("비싼 상품", 10001);
        long fiveThousand = register("오천원 상품", 5000);
        register("오천일원 상품", 5001);

        mvc.perform(get("/products").param("maxPrice", "10000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].id").value(under))
                .andExpect(jsonPath("$[1].id").value(equal))
                .andExpect(jsonPath("$[2].id").value(fiveThousand));
        mvc.perform(get("/products").param("maxPrice", "5000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(fiveThousand));
        mvc.perform(get("/products").param("maxPrice", "4999"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        mvc.perform(get("/products").param("maxPrice", String.valueOf(Long.MAX_VALUE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[2].id").value(over));
    }

    @Test
    void appliesMaxPriceWithExactNameAndPriceSort() throws Exception {
        long expensiveNote = register("노트", 10000);
        long cheapNote = register("노트", 3000);
        register("노트", 10001);
        register("노트북", 2000);

        mvc.perform(get("/products?name=노트&sort=price,asc&maxPrice=10000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(cheapNote))
                .andExpect(jsonPath("$[1].id").value(expensiveNote));
    }

    @ParameterizedTest
    @MethodSource("invalidMaxPrices")
    void rejectsInvalidMaxPrice(List<String> values) throws Exception {
        mvc.perform(get("/products").param("maxPrice", values.toArray(String[]::new)))
                .andExpect(status().isBadRequest());
    }

    static Stream<List<String>> invalidMaxPrices() {
        return Stream.of(
                List.of(""),
                List.of("   "),
                List.of("-1"),
                List.of("1.5"),
                List.of("만원"),
                List.of("9223372036854775808"),
                List.of("10000", "9000"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"name", "name=", "name=A&name=A", "name=&sort=price,asc"})
    void rejectsInvalidSearch(String query) throws Exception {
        mvc.perform(get("/products?" + query)).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsWhitespaceOnlyName() throws Exception {
        mvc.perform(get("/products").param("name", "   ")).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"sort=name,asc", "sort=price,up", "sort=", "sort",
            "sort=price,asc&sort=price,desc", "sort=price,asc&sort=price,asc", "name=A&sort=invalid"})
    void rejectsInvalidSort(String query) throws Exception {
        mvc.perform(get("/products?" + query))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void rejectsInvalidInputWithoutChangingStoredProducts(String request) throws Exception {
        long existingId = register("기존 상품", 1000);

        mvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        assertThat(products.count()).isEqualTo(1);
        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(existingId))
                .andExpect(jsonPath("$[0].name").value("기존 상품"))
                .andExpect(jsonPath("$[0].price").value(1000));
    }

    static Stream<String> invalidRequests() {
        return Stream.of(
                "{}",
                "{\"price\":1000}",
                "{\"name\":null,\"price\":1000}",
                "{\"name\":\"\",\"price\":1000}",
                "{\"name\":\"   \",\"price\":1000}",
                "{\"name\":\"" + "가".repeat(101) + "\",\"price\":1000}",
                "{\"name\":123,\"price\":1000}",
                "{\"name\":1.5,\"price\":1000}",
                "{\"name\":true,\"price\":1000}",
                "{\"name\":[],\"price\":1000}",
                "{\"name\":\"상품\"}",
                "{\"name\":\"상품\",\"price\":null}",
                "{\"name\":\"상품\",\"price\":-1}",
                "{\"name\":\"상품\",\"price\":1.5}",
                "{\"name\":\"상품\",\"price\":\"1000\"}",
                "{\"name\":\"상품\",\"price\":true}",
                "{\"name\":\"상품\",\"price\":[]}",
                "{\"name\":\"상품\",\"price\":9223372036854775808}",
                "{\"name\":",
                "null",
                "[]");
    }

    @Test
    void returnsSortErrorMessage() throws Exception {
        mvc.perform(get("/products?sort=price,asc&sort=price,desc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("sort must appear only once"));
    }

    @Test
    void listsRegisteredProducts() throws Exception {
        register("노트", 1000);
        mvc.perform(get("/products")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
    }

    private long register(String name, long price) throws Exception {
        String response = mvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"price\":" + price + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(0)))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.price").value(price))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(response, "$.id").longValue();
    }
}
