package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("news")
public class News {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    private String userNickname;
    private String title;

    @TableField("main_content")
    private String mainContent;

    private String coverPath;
    private String coverPathId;
    private String photosPath;
    private String photosPathId;

    @TableField("class")
    @JsonProperty("class")
    private String clazz;

    private Integer setNewsModal;

    @TableField("_openid")
    @JsonProperty("_openid")
    private String openid;

    private LocalDateTime date;
    private LocalDateTime dateLastModify;
    private String openidLastModify;
    private String userNicknameLastModify;
    private LocalDateTime createDate;
    private LocalDateTime mdate;
}
