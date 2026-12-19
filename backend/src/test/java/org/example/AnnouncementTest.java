package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("公告：管理员 CRUD + 普通用户只读 + 权限拦截")
class AnnouncementTest extends ApiTestSupport {

    private MvcResult createAnn(String token, String title, String content, String status) throws Exception {
        return mockMvc.perform(withToken(post("/announcements"), token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"" + title + "\",\"content\":\"" + content + "\",\"status\":\"" + status + "\"}"))
                .andReturn();
    }

    @Test
    @DisplayName("管理员发布公告 → 列表能查到 → 可以修改 → 可以删除")
    void adminCrud() throws Exception {
        String admin = token("admin");
        String title = "公告" + randomName("a");

        MvcResult created = createAnn(admin, title, "今天下午商家检修", "PUBLISHED");
        assertEquals(200, created.getResponse().getStatus());
        JsonNode body = json(created);
        int id = body.get("id").asInt();
        assertEquals(title, body.get("title").asText());
        assertEquals("admin", body.get("publisherName").asText());

        MvcResult list = getJson("/announcements?keyword=" + title, admin);
        assertEquals(1, json(list).get("total").asInt());

        MvcResult updated = mockMvc.perform(withToken(put("/announcements/" + id), admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"" + title + "（更新）\",\"content\":\"改成明天检修\"}"))
                .andReturn();
        assertEquals(200, updated.getResponse().getStatus());
        assertEquals(title + "（更新）", json(updated).get("title").asText());

        MvcResult deleted = mockMvc.perform(withToken(delete("/announcements/" + id), admin)).andReturn();
        assertEquals(200, deleted.getResponse().getStatus());
        assertEquals(404, getJson("/announcements/" + id, admin).getResponse().getStatus());
    }

    @Test
    @DisplayName("普通顾客只能看，不能发（403）")
    void studentCannotCreate() throws Exception {
        MvcResult r = createAnn(token("customer"), "顾客乱发", "不应该成功", "PUBLISHED");
        assertEquals(403, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("隐藏的公告：顾客看不到，管理员看得到")
    void hiddenAnnouncement() throws Exception {
        String admin = token("admin");
        String title = "隐藏" + randomName("h");
        MvcResult created = createAnn(admin, title, "内部公告", "HIDDEN");
        int id = json(created).get("id").asInt();

        JsonNode studentList = json(getJson("/announcements?keyword=" + title, token(("customer"))));
        assertEquals(0, studentList.get("total").asInt(), "顾客不应该看到隐藏公告");

        JsonNode adminList = json(getJson("/announcements?keyword=" + title, admin));
        assertEquals(1, adminList.get("total").asInt());

        assertEquals(404, getJson("/announcements/" + id, token("customer")).getResponse().getStatus());
    }

    @Test
    @DisplayName("非法输入：标题为空 / 内容为空 → 400")
    void validation() throws Exception {
        String admin = token("admin");
        assertEquals(400, createAnn(admin, "", "内容", "PUBLISHED").getResponse().getStatus());
        assertEquals(400, createAnn(admin, "标题", "", "PUBLISHED").getResponse().getStatus());
        assertEquals(400, createAnn(admin, "标题", "内容", "WRONG").getResponse().getStatus());
    }

    @Test
    @DisplayName("分页：发 3 条，每页 2 条")
    void pagination() throws Exception {
        String admin = token("admin");
        String title = "分页公告" + randomName("p");
        for (int i = 0; i < 3; i++) {
            createAnn(admin, title + i, "内容" + i, "PUBLISHED");
        }
        JsonNode page1 = json(getJson("/announcements?keyword=" + title + "&page=1&size=2", admin));
        assertEquals(3, page1.get("total").asInt());
        assertEquals(2, page1.get("items").size());
    }

    @Test
    @DisplayName("未登录查看公告 → 401")
    void requiresLogin() throws Exception {
        assertEquals(401, mockMvc.perform(get("/announcements")).andReturn().getResponse().getStatus());
    }
}
