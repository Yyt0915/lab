package com.rsp.init;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rsp.entity.*;
import com.rsp.mapper.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * 启动时初始化基础数据（幂等：先 count 再 insert，角色权限用 insert ignore）。
 *
 * 与人员2 RSP-DB-002 对齐的口径：
 *   4 个账号（admin / teacher / player / demo）
 *   1 个故事《红色征程》+ 4 章节
 *   12 个知识点、6 条史料
 *   60 道题（单选 36 / 多选 12 / 判断 12）、216 个选项
 *   12 个关卡，每关 5 题、每题 20 分、合计 100 分
 */
@Component
@Order(1)
public class DataInit implements CommandLineRunner {

    private static final String[] CHAPTER_TITLES = {
            "星火初燃（1919—1927）",
            "长征壮歌（1927—1936）",
            "抗战烽火（1931—1945）",
            "解放曙光（1945—1949）"
    };

    private static final String[][] KNOWLEDGE = {
            {"中共一大", "1"}, {"红船精神", "1"}, {"早期工人运动", "1"},
            {"遵义会议", "2"}, {"四渡赤水", "2"}, {"长征精神", "2"},
            {"抗日民族统一战线", "3"}, {"百团大战", "3"}, {"延安精神", "3"},
            {"三大战役", "4"}, {"渡江战役", "4"}, {"西柏坡精神", "4"}
    };

    private static final String[][] SOURCES = {
            {"中国共产党简史", "人民出版社", "2021", "1"},
            {"中国共产党历史（第一卷）", "中共党史出版社", "2011", "1"},
            {"遵义会议纪念馆", "遵义会议纪念馆", "2020", "3"},
            {"中国人民抗日战争纪念馆", "抗战馆", "2019", "3"},
            {"西柏坡纪念馆", "西柏坡纪念馆", "2020", "3"},
            {"人民网党史频道", "人民网", "2024", "4"}
    };

    /** 章节|类型(S 单选 / M 多选 / J 判断)|题干|A|B|C|D|答案|解析   —— 共 60 题 */
    private static final String[] QUESTIONS = {
            // ================= 第 1 章（15 题：9 单选 + 3 多选 + 3 判断） =================
            "1|S|中国共产党第一次全国代表大会召开于哪一年？|1919 年|1921 年|1927 年|1949 年|B|1921 年 7 月，中共一大在上海召开。",
            "1|S|中共一大最后一天的会议是在哪里举行的？|上海石库门|嘉兴南湖游船|广州农讲所|武汉江汉关|B|因受巡捕干扰，会议转移到浙江嘉兴南湖游船。",
            "1|S|五四运动爆发于哪一年？|1915 年|1919 年|1921 年|1925 年|B|1919 年 5 月 4 日，北京学生游行示威。",
            "1|S|五四运动的直接导火索是？|巴黎和会中国外交失败|二十一条签订|九一八事变|五卅惨案|A|巴黎和会将德国在山东的特权转交日本。",
            "1|S|中共二大第一次明确提出了什么？|党的最高纲领|彻底的反帝反封建民主革命纲领|武装夺取政权|工农武装割据|B|1922 年中共二大提出最低纲领。",
            "1|S|京汉铁路工人大罢工发生在哪一年？|1921 年|1923 年|1925 年|1927 年|B|1923 年 2 月，京汉铁路总工会发动大罢工。",
            "1|S|中国工人运动第一次高潮的起点是？|省港大罢工|香港海员大罢工|安源路矿罢工|开滦煤矿罢工|B|1922 年香港海员大罢工揭开序幕。",
            "1|S|中共三大作出的重要决定是？|武装反抗国民党|共产党员以个人身份加入国民党|建立农村革命根据地|实行土地革命|B|1923 年中共三大确定国共合作方针。",
            "1|S|中国国民党第一次全国代表大会召开于哪一年？|1921 年|1923 年|1924 年|1926 年|C|1924 年 1 月，国民党一大在广州召开。",
            "1|M|红船精神的内涵包括哪些？|开天辟地、敢为人先|坚定理想、百折不挠|立党为公、忠诚为民|自力更生、艰苦奋斗|A,B,C|红船精神包含首创、奋斗、奉献三个方面。",
            "1|M|中共一大的主要内容包括哪些？|确定党的名称为中国共产党|选举陈独秀为中央局书记|制定民主革命纲领|确定最低纲领|A,B|制定民主革命纲领是中共二大的内容。",
            "1|M|下列属于早期工人运动的有？|香港海员大罢工|安源路矿工人罢工|京汉铁路大罢工|五四运动|A,B,C|五四运动是学生爱国运动，不属于工人运动。",
            "1|J|中共一大召开于 1921 年。|正确|错误|||A|1921 年 7 月召开。",
            "1|J|五四运动爆发于 1919 年。|正确|错误|||A|1919 年 5 月 4 日爆发。",
            "1|J|中共二大只提出了党的最高纲领，没有提出民主革命纲领。|正确|错误|||B|中共二大第一次提出了彻底的反帝反封建民主革命纲领。",

            // ================= 第 2 章（15 题） =================
            "2|S|南昌起义发生在哪一年？|1924 年|1927 年|1931 年|1934 年|B|1927 年 8 月 1 日，打响武装反抗第一枪。",
            "2|S|八七会议确定的总方针是？|土地革命和武装反抗国民党反动派|建立抗日民族统一战线|农村包围城市|持久战|A|1927 年 8 月 7 日在汉口召开。",
            "2|S|秋收起义后毛泽东率部创建了哪个根据地？|井冈山革命根据地|鄂豫皖根据地|陕甘宁根据地|晋察冀根据地|A|1927 年 10 月到达井冈山。",
            "2|S|三湾改编的重要成果是？|确立党对军队的绝对领导|提出三大纪律八项注意|建立抗日军政大学|实行减租减息|A|支部建在连上，党指挥枪。",
            "2|S|古田会议确立的建党建军原则是？|思想建党、政治建军|党指挥枪、军民一致|三大纪律、八项注意|官兵一致、瓦解敌军|A|1929 年 12 月古田会议决议。",
            "2|S|中央红军开始长征是在哪一年？|1931 年|1933 年|1934 年|1936 年|C|1934 年 10 月，中央红军被迫战略转移。",
            "2|S|遵义会议召开于哪一年？|1934 年|1935 年|1936 年|1937 年|B|1935 年 1 月，遵义会议召开。",
            "2|S|四渡赤水发生在哪次军事行动中？|北伐战争|长征|抗日战争|解放战争|B|1935 年红军四渡赤水，摆脱敌军围追。",
            "2|S|红军三大主力会师标志长征结束，地点在？|延安|会宁|遵义|井冈山|B|1936 年 10 月，甘肃会宁会师。",
            "2|M|长征精神的内涵包括哪些？|革命理想高于天|独立自主、实事求是|顾全大局、严守纪律|闭关自守|A,B,C|长征精神还包括紧紧依靠人民群众。",
            "2|M|遵义会议的主要内容包括？|增选毛泽东为政治局常委|取消博古、李德的军事指挥权|决定北上抗日|确定土地革命路线|A,B|遵义会议解决了军事和组织问题。",
            "2|M|红军长征途中经历的重要事件包括？|四渡赤水|飞夺泸定桥|爬雪山、过草地|台儿庄战役|A,B,C|台儿庄战役发生在抗日战争时期。",
            "2|J|遵义会议召开于 1935 年 1 月。|正确|错误|||A|遵义会议是生死攸关的转折点。",
            "2|J|红军三大主力 1936 年 10 月在会宁会师，标志长征结束。|正确|错误|||A|会宁会师标志长征胜利结束。",
            "2|J|古田会议确立了思想建党、政治建军的原则。|正确|错误|||A|1929 年 12 月古田会议。",

            // ================= 第 3 章（15 题） =================
            "3|S|九一八事变发生在哪一年？|1927 年|1931 年|1937 年|1945 年|B|1931 年 9 月 18 日，日本发动侵华战争。",
            "3|S|西安事变发生在哪一年？|1931 年|1935 年|1936 年|1937 年|C|1936 年 12 月 12 日，张学良、杨虎城发动兵谏。",
            "3|S|全民族抗战开始的标志是？|九一八事变|七七事变|西安事变|八一三事变|B|1937 年 7 月 7 日卢沟桥事变。",
            "3|S|八路军取得的第一个大胜仗是？|平型关大捷|台儿庄战役|百团大战|武汉会战|A|1937 年 9 月平型关伏击战。",
            "3|S|台儿庄战役发生在哪一年？|1937 年|1938 年|1940 年|1945 年|B|1938 年春，李宗仁指挥台儿庄战役。",
            "3|S|百团大战的指挥者是？|朱德|彭德怀|林彪|贺龙|B|1940 年 8 月，彭德怀指挥百团大战。",
            "3|S|确立毛泽东思想为党的指导思想的会议是？|中共六大|中共七大|遵义会议|七届二中全会|B|1945 年中共七大将毛泽东思想写入党章。",
            "3|S|延安整风运动的主要内容包括？|反对主观主义、宗派主义、党八股|反对帝国主义|反对封建主义|反对官僚资本主义|A|1941—1945 年延安整风。",
            "3|S|日本宣布无条件投降的日期是？|1945 年 8 月 15 日|1945 年 9 月 2 日|1945 年 10 月 1 日|1946 年 1 月 1 日|A|8 月 15 日宣布投降，9 月 2 日签署投降书。",
            "3|M|抗日民族统一战线的特点包括？|全民族抗战|国共合作|共同抗日|只依靠国民党军队|A,B,C|统一战线依靠全民族力量。",
            "3|M|延安精神的内涵包括哪些？|坚定正确的政治方向|解放思想、实事求是|全心全意为人民服务|自力更生、艰苦奋斗|A,B,C,D|四个选项均为延安精神的内涵。",
            "3|M|抗日战争中的著名战役包括？|平型关大捷|台儿庄战役|百团大战|辽沈战役|A,B,C|辽沈战役属于解放战争。",
            "3|J|九一八事变发生于 1931 年。|正确|错误|||A|日本发动侵华战争的开端。",
            "3|J|百团大战发生在 1940 年，由彭德怀指挥。|正确|错误|||A|1940 年 8 月至 12 月。",
            "3|J|中共七大于 1945 年在延安召开。|正确|错误|||A|七大确立毛泽东思想为指导思想。",

            // ================= 第 4 章（15 题） =================
            "4|S|重庆谈判发生在哪一年？|1944 年|1945 年|1946 年|1949 年|B|1945 年 8 月至 10 月，毛泽东赴重庆谈判。",
            "4|S|三大战役不包括下列哪一场？|辽沈战役|淮海战役|平津战役|渡江战役|D|三大战役为辽沈、淮海、平津。",
            "4|S|辽沈战役的主要作战地区是？|东北|华东|华北|中原|A|1948 年 9 月至 11 月，解放东北全境。",
            "4|S|淮海战役以哪座城市为中心？|徐州|济南|郑州|蚌埠|A|1948 年 11 月至 1949 年 1 月。",
            "4|S|平津战役中北平实现？|和平解放|武装攻克|长期围困|主动撤离|A|1949 年 1 月，北平和平解放。",
            "4|S|渡江战役发生在哪一年？|1948 年|1949 年|1950 年|1951 年|B|1949 年 4 月，百万雄师过大江。",
            "4|S|南京解放的日期是？|1949 年 4 月 23 日|1949 年 5 月 1 日|1949 年 10 月 1 日|1948 年 12 月 1 日|A|1949 年 4 月 23 日南京解放。",
            "4|S|中共七届二中全会召开地点是？|延安|西柏坡|北京|上海|B|1949 年 3 月在西柏坡召开。",
            "4|S|中华人民共和国开国大典举行于？|1949 年 9 月 21 日|1949 年 10 月 1 日|1950 年 1 月 1 日|1949 年 12 月 26 日|B|1949 年 10 月 1 日，天安门广场。",
            "4|M|三大战役包括下列哪些？|辽沈战役|淮海战役|平津战役|渡江战役|A,B,C|渡江战役不属于三大战役。",
            "4|M|“两个务必”包括哪些内容？|谦虚谨慎、不骄不躁|艰苦奋斗|实事求是|群众路线|A,B|七届二中全会提出两个务必。",
            "4|M|渡江战役的意义包括？|解放南京|宣告国民党统治覆灭|为解放全中国奠定基础|实现北平和平解放|A,B,C|北平和平解放属于平津战役。",
            "4|J|中华人民共和国开国大典于 1949 年 10 月 1 日举行。|正确|错误|||A|天安门广场举行。",
            "4|J|中共七届二中全会于 1949 年 3 月在西柏坡召开。|正确|错误|||A|提出“两个务必”。",
            "4|J|三大战役包括渡江战役。|正确|错误|||B|三大战役为辽沈、淮海、平津。"
    };

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PermissionMapper permMapper;
    private final RolePermissionMapper rpMapper;
    private final UserRoleMapper urMapper;
    private final ClassGroupMapper classMapper;
    private final StoryMapper storyMapper;
    private final ChapterMapper chapterMapper;
    private final KnowledgePointMapper kpMapper;
    private final SourceMaterialMapper sourceMapper;
    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper optionMapper;
    private final QuestionVersionMapper versionMapper;
    private final QuestionKnowledgeMapper qkMapper;
    private final QuestionSourceMapper qsMapper;
    private final LevelMapper levelMapper;
    private final LevelQuestionMapper lqMapper;
    private final PointAccountMapper accountMapper;
    private final BadgeMapper badgeMapper;
    private final MediaAssetMapper assetMapper;
    private final BCryptPasswordEncoder encoder;

    @org.springframework.beans.factory.annotation.Autowired
    private SysConfigMapper sysConfigMapper;

    public DataInit(UserMapper userMapper, RoleMapper roleMapper, PermissionMapper permMapper,
                    RolePermissionMapper rpMapper, UserRoleMapper urMapper, ClassGroupMapper classMapper,
                    StoryMapper storyMapper, ChapterMapper chapterMapper, KnowledgePointMapper kpMapper,
                    SourceMaterialMapper sourceMapper, QuestionMapper questionMapper,
                    QuestionOptionMapper optionMapper, QuestionVersionMapper versionMapper,
                    QuestionKnowledgeMapper qkMapper, QuestionSourceMapper qsMapper,
                    LevelMapper levelMapper, LevelQuestionMapper lqMapper,
                    PointAccountMapper accountMapper, BadgeMapper badgeMapper, MediaAssetMapper assetMapper,
                    BCryptPasswordEncoder encoder) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permMapper = permMapper;
        this.rpMapper = rpMapper;
        this.urMapper = urMapper;
        this.classMapper = classMapper;
        this.storyMapper = storyMapper;
        this.chapterMapper = chapterMapper;
        this.kpMapper = kpMapper;
        this.sourceMapper = sourceMapper;
        this.questionMapper = questionMapper;
        this.optionMapper = optionMapper;
        this.versionMapper = versionMapper;
        this.qkMapper = qkMapper;
        this.qsMapper = qsMapper;
        this.levelMapper = levelMapper;
        this.lqMapper = lqMapper;
        this.accountMapper = accountMapper;
        this.badgeMapper = badgeMapper;
        this.assetMapper = assetMapper;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedRoles();
        seedPermissions();
        seedClasses();
        seedUsers();
        seedStory();
        seedKnowledge();
        seedSources();
        seedQuestions();
        seedLevels();
        seedBadges();
        seedPointAccounts();
        seedConfigs();
    }

    private void seedRoles() {
        if (roleMapper.selectCount(null) > 0) {
            return;
        }
        String[][] roles = {
                {"GUEST", "游客"}, {"PLAYER", "玩家"},
                {"CONTENT_ADMIN", "内容管理员"}, {"SYS_ADMIN", "系统管理员"}
        };
        for (String[] r : roles) {
            Role role = new Role();
            role.setRoleCode(r[0]);
            role.setRoleName(r[1]);
            role.setIsBuiltin(1);
            role.setStatus(0);
            roleMapper.insert(role);
        }
    }

    private void seedPermissions() {
        if (permMapper.selectCount(null) == 0) {
            String[][] perms = {
                    {"story:view", "浏览故事", "M2"}, {"story:manage", "故事管理", "M2"},
                    {"question:manage", "题库管理", "M3"}, {"level:manage", "关卡管理", "M3"},
                    {"level:play", "闯关", "M4"}, {"report:self", "本人报告", "M5"},
                    {"report:all", "全部报告", "M5"}, {"user:manage", "用户管理", "M7"},
                    {"audit:view", "审计查看", "M7"}, {"system:config", "系统配置", "M7"}
            };
            for (String[] p : perms) {
                Permission pm = new Permission();
                pm.setPermCode(p[0]);
                pm.setPermName(p[1]);
                pm.setModuleCode(p[2]);
                pm.setDataScope(3);
                permMapper.insert(pm);
            }
        }
        int[][] mapping = {
                {1, 1},
                {2, 1}, {2, 5}, {2, 6},
                {3, 1}, {3, 2}, {3, 3}, {3, 4}, {3, 6}, {3, 7},
                {4, 1}, {4, 2}, {4, 3}, {4, 4}, {4, 5},
                {4, 6}, {4, 7}, {4, 8}, {4, 9}, {4, 10}
        };
        for (int[] m : mapping) {
            rpMapper.add((long) m[0], (long) m[1]);
        }
    }

    private void seedClasses() {
        if (classMapper.selectCount(null) > 0) {
            return;
        }
        String[][] classes = {
                {"信息安全 2401", "计算机科学与技术", "2024"},
                {"保密技术 2401", "计算机科学与技术", "2024"}
        };
        for (String[] c : classes) {
            ClassGroup g = new ClassGroup();
            g.setClassName(c[0]);
            g.setCollege(c[1]);
            g.setGrade(Integer.valueOf(c[2]));
            g.setStatus(0);
            classMapper.insert(g);
        }
    }

    /** 与人员2 文档一致的 4 个初始账号 */
    private void seedUsers() {
        if (userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getUsername, "admin")) > 0) {
            return;
        }
        createUser("admin", "Admin@2026", "系统管理员", null, 4L);
        createUser("teacher", "Teacher@2026", "内容管理员", null, 3L);
        createUser("player", "Player@2026", "玩家一号", 1L, 2L);
        createUser("demo", "Demo@2026", "玩家二号", 2L, 2L);
    }

    private void createUser(String username, String password, String nickname, Long classId, Long roleId) {
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode(password));
        u.setNickname(nickname);
        u.setClassId(classId);
        u.setStatus(0);
        u.setLoginFailCount(0);
        userMapper.insert(u);
        urMapper.add(u.getUserId(), roleId, 1L);
    }

    private void seedStory() {
        if (storyMapper.selectCount(null) > 0) {
            backfillCovers();
            return;
        }
        Story s = new Story();
        s.setTitle("红色征程");
        s.setSubtitle("四个历史阶段的沉浸式闯关");
        s.setSummary("从星火初燃到解放曙光，四章十二关六十题。");
        s.setEra("1919—1949");
        s.setSortNo(1);
        s.setPublishStatus(2);
        s.setPublishedAt(LocalDateTime.now(ZoneOffset.UTC));
        s.setIsDeleted(0);
        s.setVersion(1);
        // 封面素材：随代码发布在 resources/static/covers 下，无需外部上传
        s.setCoverAssetId(assetIfAbsent("story.png", "/covers/story.png"));
        storyMapper.insert(s);

        for (int i = 0; i < CHAPTER_TITLES.length; i++) {
            Chapter c = new Chapter();
            c.setStoryId(s.getStoryId());
            c.setTitle(CHAPTER_TITLES[i]);
            c.setSummary("第 " + (i + 1) + " 个历史阶段");
            c.setSceneAssetId(assetIfAbsent("chapter" + (i + 1) + ".png",
                    "/covers/chapter" + (i + 1) + ".png"));
            c.setUnlockMode(0);
            c.setSortNo(i + 1);
            c.setStatus(1);
            c.setIsDeleted(0);
            c.setVersion(1);
            chapterMapper.insert(c);
        }
    }

    /** 老库补封面：故事与章节还没有素材时补上，不改动其它字段 */
    private void backfillCovers() {
        List<Story> stories = storyMapper.selectList(Wrappers.<Story>lambdaQuery()
                .orderByAsc(Story::getStoryId));
        for (Story s : stories) {
            if (s.getCoverAssetId() == null) {
                Story up = new Story();
                up.setStoryId(s.getStoryId());
                up.setCoverAssetId(assetIfAbsent("story.png", "/covers/story.png"));
                storyMapper.updateById(up);
            }
            List<Chapter> cs = chapterMapper.selectList(Wrappers.<Chapter>lambdaQuery()
                    .eq(Chapter::getStoryId, s.getStoryId()).orderByAsc(Chapter::getSortNo));
            for (Chapter c : cs) {
                if (c.getSceneAssetId() == null) {
                    int n = c.getSortNo() == null ? 1 : Math.min(4, c.getSortNo());
                    Chapter up = new Chapter();
                    up.setChapterId(c.getChapterId());
                    up.setSceneAssetId(assetIfAbsent("chapter" + n + ".png", "/covers/chapter" + n + ".png"));
                    chapterMapper.updateById(up);
                }
            }
        }
    }

    /** 素材记录不存在时插入一条，返回 assetId；封面图随代码打包，不依赖现场上传 */
    private Long assetIfAbsent(String fileName, String url) {
        MediaAsset exist = assetMapper.selectOne(Wrappers.<MediaAsset>lambdaQuery()
                .eq(MediaAsset::getFileUrl, url).last("limit 1"));
        if (exist != null) {
            return exist.getAssetId();
        }
        MediaAsset m = new MediaAsset();
        m.setAssetType(1);
        m.setFileName(fileName);
        m.setFileUrl(url);
        m.setMimeType("image/png");
        m.setFileSize(0L);
        m.setCopyrightNote("自绘示意图，无版权争议");
        m.setStorageType(1);
        m.setUploaderId(1L);
        m.setStatus(0);
        assetMapper.insert(m);
        return m.getAssetId();
    }

    private void seedKnowledge() {
        if (kpMapper.selectCount(null) > 0) {
            return;
        }
        for (int i = 0; i < KNOWLEDGE.length; i++) {
            KnowledgePoint k = new KnowledgePoint();
            k.setKnowledgeName(KNOWLEDGE[i][0]);
            k.setChapterId(Long.valueOf(KNOWLEDGE[i][1]));
            k.setDescription(KNOWLEDGE[i][0] + "相关史实与精神内涵");
            k.setKeywords(KNOWLEDGE[i][0]);
            k.setSortNo(i % 3 + 1);
            kpMapper.insert(k);
        }
    }

    private void seedSources() {
        if (sourceMapper.selectCount(null) > 0) {
            return;
        }
        for (String[] s : SOURCES) {
            SourceMaterial m = new SourceMaterial();
            m.setTitle(s[0]);
            m.setPublisher(s[1]);
            m.setPublishYear(Integer.valueOf(s[2]));
            m.setSourceType(Integer.valueOf(s[3]));
            m.setVerified(1);
            m.setVerifiedBy(1L);
            sourceMapper.insert(m);
        }
    }

    private void seedQuestions() {
        if (questionMapper.selectCount(null) > 0) {
            return;
        }
        int index = 0;
        // 知识点题量分布（按人员2 文档表 20）：第 1 章 5/3/7，其余章 5/5/5
        int[][] DIST = {{5, 3, 7}, {5, 5, 5}, {5, 5, 5}, {5, 5, 5}};
        int[] pos = new int[5];

        for (String line : QUESTIONS) {
            String[] f = line.split("\\|", -1);
            int chapter = Integer.parseInt(f[0]);
            int posInChapter = pos[chapter]++;
            String type = f[1];
            String stem = f[2];
            String[] contents = {f[3], f[4], f[5], f[6]};
            String answer = f[7];
            String analysis = f[8];

            int questionType = "M".equals(type) ? 2 : ("J".equals(type) ? 3 : 1);
            int optionCount = "J".equals(type) ? 2 : 4;
            String[] keys = {"A", "B", "C", "D"};

            Question q = new Question();
            q.setQuestionType(questionType);
            q.setStem(stem);
            q.setDifficulty(Math.min(3, chapter));
            q.setAnalysis(analysis);
            q.setCurrentVersion(1);
            q.setStatus(1);
            q.setCreatedBy(1L);
            q.setIsDeleted(0);
            q.setVersion(1);
            questionMapper.insert(q);
            Long qid = q.getQuestionId();

            for (int i = 0; i < optionCount; i++) {
                QuestionOption o = new QuestionOption();
                o.setQuestionId(qid);
                o.setOptionKey(keys[i]);
                o.setContent(contents[i]);
                o.setIsCorrect(answer.contains(keys[i]) ? 1 : 0);
                o.setSortNo(i + 1);
                optionMapper.insert(o);
            }

            QuestionVersion v = new QuestionVersion();
            v.setQuestionId(qid);
            v.setVersion(1);
            v.setStem(stem);
            v.setOptionsJson(optionsJson(keys, contents, optionCount, answer));
            v.setAnswerJson(answersJson(answer));
            v.setAnalysis(analysis);
            v.setDifficulty(q.getDifficulty());
            v.setCreatedBy(1L);
            v.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
            versionMapper.insert(v);

            QuestionKnowledge qk = new QuestionKnowledge();
            qk.setQuestionId(qid);
            // 按 DIST 计算该题属于本章第几个知识点
            int acc = 0;
            int kIdx = 2;
            for (int k = 0; k < 3; k++) {
                acc += DIST[chapter - 1][k];
                if (posInChapter < acc) {
                    kIdx = k;
                    break;
                }
            }
            qk.setKnowledgeId((long) ((chapter - 1) * 3 + kIdx + 1));
            qk.setWeight(new BigDecimal("1.00"));
            qk.setIsPrimary(1);
            qkMapper.insert(qk);

            QuestionSource qs = new QuestionSource();
            qs.setQuestionId(qid);
            qs.setSourceId((long) (chapter % 6 + 1));
            qs.setQuote(analysis);
            qs.setIsPrimary(1);
            qsMapper.insert(qs);

            index++;
        }
    }

    private String optionsJson(String[] keys, String[] contents, int count, String answer) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append("{\"key\":\"").append(keys[i])
              .append("\",\"content\":\"").append(contents[i].replace("\"", "'"))
              .append("\",\"is_correct\":").append(answer.contains(keys[i]) ? 1 : 0).append('}');
        }
        return sb.append(']').toString();
    }

    private String answersJson(String answer) {
        StringBuilder sb = new StringBuilder("[");
        String[] parts = answer.split(",");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('"').append(parts[i].trim()).append('"');
        }
        return sb.append(']').toString();
    }

    /** 12 关，每关 5 题，每题 20 分，合计 100 分 */
    private void seedLevels() {
        if (levelMapper.selectCount(null) > 0) {
            return;
        }
        String[][] titles = {
                {"觉醒年代", "红船启航", "工运浪潮"},
                {"遵义转折", "四渡赤水", "雪山草地"},
                {"统一战线", "百团大战", "延安岁月"},
                {"三大战役", "渡江战役", "西柏坡答卷"}
        };
        List<Question> all = questionMapper.selectList(Wrappers.<Question>lambdaQuery()
                .orderByAsc(Question::getQuestionId));

        int cursor = 0;
        for (int chapter = 1; chapter <= 4; chapter++) {
            for (int levelIdx = 0; levelIdx < 3; levelIdx++) {
                Level level = new Level();
                level.setChapterId((long) chapter);
                level.setTitle(titles[chapter - 1][levelIdx]);
                level.setIntro("第 " + chapter + " 章第 " + (levelIdx + 1) + " 关");
                level.setQuestionCount(5);
                level.setTimeLimitSec(600);
                level.setPassScore(new BigDecimal("60.00"));
                level.setMaxAttemptPerDay(3);
                level.setStarRule("{\"1\":60,\"2\":80,\"3\":100}");
                level.setRandomQuestion(0);
                level.setRandomOption(0);
                level.setSortNo(levelIdx + 1);
                level.setStatus(1);
                level.setIsDeleted(0);
                level.setVersion(1);
                levelMapper.insert(level);

                for (int i = 0; i < 5 && cursor < all.size(); i++) {
                    Question q = all.get(cursor++);
                    LevelQuestion lq = new LevelQuestion();
                    lq.setLevelId(level.getLevelId());
                    lq.setQuestionId(q.getQuestionId());
                    lq.setSeq(i + 1);
                    lq.setScore(new BigDecimal("20.00"));
                    lq.setQuestionVersion(q.getCurrentVersion());
                    lqMapper.insert(lq);
                }
            }
        }
    }

    /** 6 个徽章 + 系统参数 */
    private void seedBadges() {
        if (badgeMapper.selectCount(null) > 0) {
            return;
        }
        String[][] badges = {
                {"FIRST_PASS", "初出茅庐", "1", "1"},
                {"FULL_SCORE", "满分通关", "2", "100"},
                {"CHAPTER1", "星火初燃", "3", "1"},
                {"CHAPTER4", "解放曙光", "3", "4"},
                {"POINTS_500", "积分达人", "5", "500"},
                {"STREAK_7", "持之以恒", "4", "7"}
        };
        for (String[] b : badges) {
            Badge badge = new Badge();
            badge.setBadgeCode(b[0]);
            badge.setBadgeName(b[1]);
            badge.setRuleType(Integer.valueOf(b[2]));
            badge.setRuleValue(b[3]);
            badge.setStatus(0);
            badgeMapper.insert(badge);
        }
    }

    /** 每个账号一个积分账户（余额 0），供人员4 的积分链路使用 */
    private void seedPointAccounts() {
        if (accountMapper.selectCount(null) > 0) {
            return;
        }
        List<User> users = userMapper.selectList(Wrappers.<User>lambdaQuery().orderByAsc(User::getUserId));
        for (User u : users) {
            PointAccount a = new PointAccount();
            a.setUserId(u.getUserId());
            a.setBalance(0);
            a.setTotalEarned(0);
            a.setTotalSpent(0);
            a.setVersion(0);
            accountMapper.insert(a);
        }
    }

    /** 12 项系统参数，取值见人员2 文档表 21 / 人员4 细则附录 A */
    private void seedConfigs() {
        if (sysConfigMapper.selectCount(null) > 0) {
            return;
        }
        Object[][] cfgs = {
                {"point.daily_limit", "300", 2, "每日积分上限"},
                {"point.first_pass_bonus", "20", 2, "首次通关奖励"},
                {"point.time_bonus_per_min", "1", 2, "剩余每分钟奖励"},
                {"point.time_bonus_max", "10", 2, "单关时间奖励封顶"},
                {"point.bonus_scope", "first_pass", 1, "时间奖励范围"},
                {"attempt.timeout_sweep_sec", "60", 2, "超时扫描间隔"},
                {"attempt.abnormal_min_duration", "60", 2, "异常短时提交阈值"},
                {"attempt.abnormal_min_accuracy", "0.8", 1, "异常短时正确率阈值"},
                {"rank.total_limit", "50", 2, "总榜返回条数"},
                {"rank.cache_seconds", "60", 2, "总榜缓存时长"},
                {"content.upload_prefix", "uploads/", 1, "素材本地路径前缀"},
                {"attempt.max_per_day_default", "3", 2, "每日重试默认值"}
        };
        for (Object[] c : cfgs) {
            SysConfig s = new SysConfig();
            s.setConfigKey((String) c[0]);
            s.setConfigValue((String) c[1]);
            s.setValueType((Integer) c[2]);
            s.setDescription((String) c[3]);
            s.setUpdatedBy(1L);
            sysConfigMapper.insert(s);
        }
    }
}