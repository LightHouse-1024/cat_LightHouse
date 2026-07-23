package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("feedback")
public class Feedback {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    private String openid;
    private String catId;
    private LocalDateTime openDate;
    private String feedbackInfo;
    private String contactInfo;
    private Integer dealed;
    private String replyInfo;
    private LocalDateTime replyDate;
    private LocalDateTime dealDate;
    private Integer repliable;
    private LocalDateTime createDate;
    private LocalDateTime mdate;
}
