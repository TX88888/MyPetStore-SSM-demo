package org.csu.mypetstore.template;

import org.csu.mypetstore.dto.CategoryPath;
import org.csu.mypetstore.dto.LoginUser;
import org.csu.mypetstore.dto.ProductDetail;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.thymeleaf.context.Context;
import org.thymeleaf.context.IExpressionContext;
import org.thymeleaf.linkbuilder.StandardLinkBuilder;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 商品详情页模板测试：直接渲染 templates/Product.html，校验相册、封面回退、售罄、
 * 文本转义与已移除模块等分支，不启动 Spring、不依赖数据库。
 */
class ProductTemplateTest {

    private static final CategoryPath PATH = new CategoryPath(1L, "犬类", 101L, "宠物");
    private static final String COVER = "images/products/cover.jpg";

    private SpringTemplateEngine templateEngine;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");

        templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);
        // 模板含 @{...} 站内链接：非 Web 环境将上下文路径固定为空，直接输出根相对路径
        templateEngine.setLinkBuilder(new StandardLinkBuilder() {
            @Override
            protected String computeContextPath(IExpressionContext context, String base,
                                                Map<String, Object> parameters) {
                return "";
            }
        });
    }

    private static ProductDetail detail(String coverImage, String summary, String description,
                                        BigDecimal price, int stock, List<ProductDetail.Image> images) {
        return new ProductDetail(
                1L, "K9-BGL-03", "比格犬", summary, description,
                coverImage, price, stock, stock == 0, PATH, images);
    }

    private static ProductDetail detail(List<ProductDetail.Image> images) {
        return detail(COVER, "详情页单测教学商品。", "详情第一行\n详情第二行",
                new BigDecimal("128.00"), 10, images);
    }

    private String render(ProductDetail product) {
        return render(product, null, null);
    }

    private String render(ProductDetail product, LoginUser currentUser, String csrfToken) {
        Context context = new Context();
        context.setVariable("product", product);
        context.setVariable("currentUser", currentUser);
        context.setVariable("_csrf", csrfToken);
        return templateEngine.process("Product", context);
    }

    @Test
    @DisplayName("正常相册：渲染核心信息、面包屑、缩略图与禁用加购")
    void detail_withAlbum_rendersCoreInfoAndGallery() {
        String html = render(detail(List.of(
                new ProductDetail.Image("images/products/K9-BGL-03/1.jpg", "教学展示图1"),
                new ProductDetail.Image("images/products/K9-BGL-03/2.jpg", "教学展示图2"),
                new ProductDetail.Image("images/products/K9-BGL-03/3.jpg", ""))));

        assertThat(html)
                .contains("<title>MyPetStore | 比格犬</title>")
                .contains("SKU: K9-BGL-03")
                .contains("详情页单测教学商品。")
                .contains("￥128.00")
                .contains("库存 10 件")
                .contains("犬类")
                .contains("宠物")
                .contains("/category?categoryId=1")
                .contains("/category?categoryId=101")
                .contains("返回商品列表")
                .contains("id=\"productThumbs\"")
                .contains("查看第 1 张图片")
                .contains("查看第 2 张图片")
                .contains("查看第 3 张图片")
                .contains("data-src=\"/images/products/K9-BGL-03/2.jpg\"")
                .contains("data-alt=\"教学展示图2\"")
                .contains("data-alt=\"比格犬\"")
                .contains("value=\"1\" min=\"1\" max=\"99\"")
                .contains("详情第一行\n详情第二行")
                .contains("white-space: pre-line")
                .doesNotContain("no-album\"")
                .doesNotContain("/images/products/cover.jpg")
                .doesNotContain("你可能还喜欢")
                .doesNotContain("立即购买")
                .doesNotContain("服务方案")
                .doesNotContain("配送方式")
                .doesNotContain("会员价");
        assertThat(html)
                .containsPattern("<img id=\"productImage\"[^>]*src=\"/images/products/K9-BGL-03/1\\.jpg\"")
                .containsPattern("<button[^>]*disabled[^>]*>加入购物车</button>");
    }

    @Test
    @DisplayName("无相册：主图回退封面，alt 回退商品名，不渲染缩略图")
    void detail_withoutAlbum_fallsBackToCover() {
        String html = render(detail(List.of()));

        assertThat(html)
                .containsPattern("class=\"product-gallery product-gallery--store\\s+no-album\"")
                .contains("mpaImageFallback")
                .doesNotContain("id=\"productThumbs\"")
                .doesNotContain("data-src=");
        assertThat(html)
                .containsPattern("<img id=\"productImage\"[^>]*src=\"/images/products/cover\\.jpg\"")
                .containsPattern("<img id=\"productImage\"[^>]*alt=\"比格犬\"");
    }

    @Test
    @DisplayName("无相册且封面为空：主图回退占位图 /images/logo.png")
    void detail_withoutAlbumAndBlankCover_usesPlaceholder() {
        ProductDetail product = detail("   ", "详情页单测教学商品。", "详情第一行\n详情第二行",
                new BigDecimal("128.00"), 10, List.of());

        String html = render(product);

        assertThat(html)
                .containsPattern("class=\"product-gallery product-gallery--store\\s+no-album\"")
                .doesNotContain("id=\"productThumbs\"")
                .doesNotContain("data-src=");
        assertThat(html)
                .containsPattern("<img id=\"productImage\"[^>]*src=\"/images/logo\\.png\"");
    }

    @Test
    @DisplayName("零库存售罄：展示缺货状态且加购按钮禁用为暂时缺货")
    void detail_soldOut_rendersUnavailableState() {
        ProductDetail product = detail(COVER, "详情页单测教学商品。", "详情第一行\n详情第二行",
                new BigDecimal("128.00"), 0, List.of());

        String html = render(product);

        assertThat(html)
                .contains("badge--danger")
                .contains("暂时缺货")
                .doesNotContain("库存 0 件")
                .doesNotContain(">加入购物车</button>");
        assertThat(html)
                .containsPattern("<button[^>]*disabled[^>]*>暂时缺货</button>");
    }

    @Test
    @DisplayName("简介与详情中的标签被转义输出，同时保留换行")
    void detail_scriptText_isEscapedAndKeepsLineBreaks() {
        String description = "<script>alert('x')</script>\n第二行";
        ProductDetail product = detail(COVER, "<b>简介</b>", description,
                new BigDecimal("128.00"), 10, List.of());

        String html = render(product);

        assertThat(html)
                .doesNotContain("<script>alert")
                .doesNotContain("<b>简介</b>")
                .contains("&lt;script&gt;alert")
                .contains("&lt;b&gt;简介&lt;/b&gt;")
                .contains("\n第二行");
    }

    @Test
    @DisplayName("价格格式化为两位小数，简介与详情为空时展示默认文案")
    void detail_priceFormatAndEmptyTexts_useFallbacks() {
        ProductDetail product = detail(COVER, "", "", new BigDecimal("59.9"), 10, List.of());

        String html = render(product);

        assertThat(html)
                .contains("￥59.90")
                .contains("暂无简介")
                .contains("暂无详情描述");

        ProductDetail noPrice = detail(COVER, "简介", "详情", null, 10, List.of());
        assertThat(render(noPrice)).contains("￥0.00");
    }

    @Test
    @DisplayName("游客页头：显示会员登录链接与指向订单的「我的」，不渲染退出表单")
    void header_guest_showsLoginLink() {
        String html = render(detail(List.of()), null, "csrf-token-1");

        assertThat(html)
                .contains("<a class=\"member-link\" href=\"/signon\">会员登录 <span>→</span></a>")
                .contains("href=\"/orders\">我的</a>")
                .doesNotContain("member-actions")
                .doesNotContain("action=\"/logout\"");
    }

    @Test
    @DisplayName("已登录页头：转义显示名并展示带 CSRF 的退出表单，不再显示登录链接")
    void header_loggedIn_showsEscapedDisplayNameAndLogoutForm() {
        LoginUser user = new LoginUser(1L, "alice", "<b>林同学</b>");

        String html = render(detail(List.of()), user, "csrf-token-1");

        assertThat(html)
                .contains("class=\"member-actions\"")
                .contains("<small>你好，</small>")
                .contains("&lt;b&gt;林同学&lt;/b&gt;")
                .contains("<form action=\"/logout\" method=\"post\">")
                .contains("name=\"_csrf\" value=\"csrf-token-1\"")
                .contains(">退出</button>")
                .doesNotContain("<b>林同学</b>")
                .doesNotContain("会员登录");
    }

    @Test
    @DisplayName("已登录但显示名为空时，页头回退显示用户名")
    void header_loggedInWithBlankDisplayName_fallsBackToUsername() {
        String html = render(detail(List.of()), new LoginUser(2L, "bob", null), "csrf-token-1");

        assertThat(html)
                .contains("<small>你好，</small><b>bob</b>")
                .doesNotContain("会员登录");
    }
}
