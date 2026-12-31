package com.voctex.data.history;

import androidx.annotation.NonNull;

import com.voctex.data.history.HistoryEvent.Category;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 内置精选历史事迹库，用于无网络或远端接口暂不可用时提供离线兜底展示。
 * 优先匹配精确的「月-日」，若当天尚未收录精确条目，则返回当月精选历史里程碑。
 */
public final class HistoryBuiltInData {
    private static final Map<Integer, List<HistoryEvent>> EXACT_ZH = new HashMap<>();
    private static final Map<Integer, List<HistoryEvent>> EXACT_EN = new HashMap<>();
    private static final Map<Integer, List<HistoryEvent>> MONTH_ZH = new HashMap<>();
    private static final Map<Integer, List<HistoryEvent>> MONTH_EN = new HashMap<>();

    static {
        // 12月30日与年底重要日期精选（中英双语）
        putExact(12, 30,
                List.of(
                        new HistoryEvent(2006, Category.EVENT, "世界首条高速磁浮示范运营线运行稳步拓展",
                                "全球高速轨道交通与磁悬浮技术进入商业化成熟阶段，为现代城市群快速通勤奠定重要工程基础。", ""),
                        new HistoryEvent(1922, Category.EVENT, "苏维埃社会主义共和国联盟正式成立",
                                "全苏第一次苏维埃代表大会在莫斯科通过《苏联成立宣言》与条约，成为二十世纪最具深远影响的国际格局事件之一。", ""),
                        new HistoryEvent(1903, Category.EVENT, "莱特兄弟动力飞行引发全球航空技术浪潮",
                                "继首次可控动力飞行成功后，欧美各国工程界展开系统化空气动力学与飞行器结构研究。", ""),
                        new HistoryEvent(1865, Category.BIRTH, "英国作家鲁德亚德·吉卜林诞辰",
                                "诺贝尔文学奖得主，代表作《丛林之书》《如果》脍炙人口，是首位获此殊荣的英语作家。", ""),
                        new HistoryEvent(1944, Category.DEATH, "法国作家罗曼·罗兰逝世",
                                "诺贝尔文学奖得主，著有《约翰·克利斯朵夫》《名人传》，以人文主义精神激励了数代读者。", "")
                ),
                List.of(
                        new HistoryEvent(1922, Category.EVENT, "Formation of the Soviet Union",
                                "The Treaty on the Creation of the USSR was approved in Moscow, reshaping twentieth-century geopolitics.", ""),
                        new HistoryEvent(1865, Category.BIRTH, "Rudyard Kipling born",
                                "English novelist and poet known for The Jungle Book and the poem If—, awarded the 1907 Nobel Prize in Literature.", ""),
                        new HistoryEvent(1944, Category.DEATH, "Romain Rolland died",
                                "French dramatist and Nobel laureate celebrated for Jean-Christophe and his lifelong advocacy of humanism.", "")
                ));

        putExact(12, 27,
                List.of(
                        new HistoryEvent(1571, Category.BIRTH, "德国天文学家约翰内斯·开普勒诞辰",
                                "提出行星运动三大定律，奠定了天体力学与牛顿万有引力定律的重要基础，也是 Kepler 项目的灵感之源。", ""),
                        new HistoryEvent(1831, Category.EVENT, "达尔文乘“贝格尔号”启航环球考察",
                                "历时五年的科学航行为《物种起源》和现代进化论积累了关键的地质与生物标本。", ""),
                        new HistoryEvent(1822, Category.BIRTH, "法国微生物学家路易·巴斯德诞辰",
                                "确立微生物致病学说并发明巴氏消毒法与狂犬病疫苗，被誉为现代微生物学奠基人。", "")
                ),
                List.of(
                        new HistoryEvent(1571, Category.BIRTH, "Johannes Kepler born",
                                "German astronomer and mathematician who formulated the three laws of planetary motion.", ""),
                        new HistoryEvent(1831, Category.EVENT, "Charles Darwin departs on HMS Beagle",
                                "The five-year scientific voyage laid the empirical foundation for On the Origin of Species.", ""),
                        new HistoryEvent(1822, Category.BIRTH, "Louis Pasteur born",
                                "French chemist and microbiologist renowned for pasteurization and germ theory.", "")
                ));

        putExact(1, 1,
                List.of(
                        new HistoryEvent(1983, Category.EVENT, "ARPANET 全面切换至 TCP/IP 协议",
                                "这一天被广泛视为现代互联网诞生的里程碑，TCP/IP 成为全球网络互联的统一基石。", ""),
                        new HistoryEvent(1912, Category.EVENT, "中华民国临时政府在南京成立",
                                "孙中山就任临时大总统，标志着延续两千余年的封建帝制走向终结。", "")
                ),
                List.of(
                        new HistoryEvent(1983, Category.EVENT, "ARPANET adopts TCP/IP",
                                "Standardizing on TCP/IP marked the foundational birthday of the modern Internet.", "")
                ));

        putExact(7, 20,
                List.of(
                        new HistoryEvent(1969, Category.EVENT, "阿波罗 11 号成功登月",
                                "宇航员尼尔·阿姆斯特朗踏上月球表面，人类首次在地球以外的天体留下足迹。", ""),
                        new HistoryEvent(1976, Category.EVENT, "“海盗 1 号”探测器成功着陆火星",
                                "传回人类首批清晰的火星地表照片，开启了火星原位科学探测的新纪元。", "")
                ),
                List.of(
                        new HistoryEvent(1969, Category.EVENT, "Apollo 11 Moon landing",
                                "Neil Armstrong and Buzz Aldrin became the first humans to walk on the lunar surface.", ""),
                        new HistoryEvent(1976, Category.EVENT, "Viking 1 lands on Mars",
                                "Transmitted the first sustained close-up surface images from Mars.", "")
                ));

        putExact(10, 1,
                List.of(
                        new HistoryEvent(1949, Category.EVENT, "中华人民共和国成立",
                                "北京天安门广场举行开国大典，开启了中国历史的新纪元。", ""),
                        new HistoryEvent(1964, Category.EVENT, "东海道新干线正式通车",
                                "连接东京与大阪的全球首条商业运营高速铁路投入使用，改写了现代铁路运输史。", "")
                ),
                List.of(
                        new HistoryEvent(1964, Category.EVENT, "Tokaido Shinkansen opens",
                                "The world's first high-speed rail line began regular passenger service between Tokyo and Osaka.", "")
                ));

        // 12 个月的离线精选历史事迹兜底
        putMonth(1,
                List.of(
                        new HistoryEvent(1983, Category.EVENT, "TCP/IP 成为互联网标准协议",
                                "全球计算机网络实现跨体系互联互通，为万维网与移动互联网铺平道路。", ""),
                        new HistoryEvent(1643, Category.BIRTH, "艾萨克·牛顿诞辰",
                                "经典力学与微积分奠基人，其《自然哲学的数学原理》深刻影响了现代物理学。", ""),
                        new HistoryEvent(1905, Category.EVENT, "相对论与现代物理学曙光初现",
                                "二十世纪初物理学迎来革命性突破，时空观与量子理论逐步成型。", "")
                ),
                List.of(
                        new HistoryEvent(1983, Category.EVENT, "TCP/IP becomes the standard Internet protocol",
                                "Interconnected networks unified around a common packet-switching architecture.", ""),
                        new HistoryEvent(1643, Category.BIRTH, "Isaac Newton born",
                                "Formulated the laws of motion, universal gravitation, and foundational calculus.", "")
                ));
        putMonth(2,
                List.of(
                        new HistoryEvent(1946, Category.EVENT, "世界上第一台通用电子计算机 ENIAC 问世",
                                "电子数字积分计算机在美国公开展示，拉开了现代电子计算时代的序幕。", ""),
                        new HistoryEvent(1809, Category.BIRTH, "查尔斯·达尔文诞辰",
                                "英国博物学家，提出自然选择学说，彻底改变了人类对生命演化的认知。", ""),
                        new HistoryEvent(1564, Category.BIRTH, "伽利略·伽利雷诞辰",
                                "近代观测天文学与实验物理学之父，率先用望远镜观测木星卫星与月面环形山。", "")
                ),
                List.of(
                        new HistoryEvent(1946, Category.EVENT, "ENIAC unveiled",
                                "One of the earliest programmable general-purpose electronic digital computers was demonstrated.", ""),
                        new HistoryEvent(1564, Category.BIRTH, "Galileo Galilei born",
                                "Pioneered telescopic astronomy and experimental physics.", "")
                ));
        putMonth(3,
                List.of(
                        new HistoryEvent(1989, Category.EVENT, "蒂姆·伯纳斯-李提出万维网构想",
                                "在欧洲核子研究中心提交信息管理提案，催生了 HTTP、HTML 与全球万维网。", ""),
                        new HistoryEvent(1879, Category.BIRTH, "阿尔伯特·爱因斯坦诞辰",
                                "提出狭义与广义相对论并阐释光电效应，被公认为现代物理学巨匠。", ""),
                        new HistoryEvent(1876, Category.EVENT, "亚历山大·贝尔完成首次电话通话",
                                "人类远距离实时语音通信从此迈出历史性第一步。", "")
                ),
                List.of(
                        new HistoryEvent(1989, Category.EVENT, "World Wide Web proposal published",
                                "Tim Berners-Lee outlined the hypertext system that grew into the modern web.", ""),
                        new HistoryEvent(1879, Category.BIRTH, "Albert Einstein born",
                                "Developed the theory of relativity and earned the 1921 Nobel Prize in Physics.", "")
                ));
        putMonth(4,
                List.of(
                        new HistoryEvent(1970, Category.EVENT, "中国第一颗人造地球卫星“东方红一号”发射成功",
                                "卫星顺利进入预定轨道并播送《东方红》乐曲，中国由此迈入航天时代。", ""),
                        new HistoryEvent(1990, Category.EVENT, "哈勃空间望远镜成功发射升空",
                                "摆脱地球大气干扰后，哈勃发回了无数震撼人心的深空星系图像。", ""),
                        new HistoryEvent(1452, Category.BIRTH, "列奥纳多·达·芬奇诞辰",
                                "文艺复兴时期博学家，在绘画、解剖学、建筑与机械设计领域均留下不朽成就。", "")
                ),
                List.of(
                        new HistoryEvent(1990, Category.EVENT, "Hubble Space Telescope launched",
                                "Orbiting above Earth's atmosphere, Hubble transformed observational astronomy.", ""),
                        new HistoryEvent(1452, Category.BIRTH, "Leonardo da Vinci born",
                                "Renaissance polymath celebrated across art, engineering, and natural science.", "")
                ));
        putMonth(5,
                List.of(
                        new HistoryEvent(1844, Category.EVENT, "人类第一条长途有线电报线路发出电文",
                                "萨缪尔·莫尔斯发出电报讯息，开启了全球电讯高速传输的新时代。", ""),
                        new HistoryEvent(1953, Category.EVENT, "人类首次成功登顶珠穆朗玛峰",
                                "埃德蒙·希拉里与丹增·诺盖登上世界之巅，创造了登山史上的壮举。", ""),
                        new HistoryEvent(1995, Category.EVENT, "Java 编程语言正式发布",
                                "以“一次编写，到处运行”理念深刻影响了企业级后端与移动生态发展。", "")
                ),
                List.of(
                        new HistoryEvent(1995, Category.EVENT, "Java programming language announced",
                                "Introduced portable bytecode execution across desktop, server, and mobile platforms.", ""),
                        new HistoryEvent(1953, Category.EVENT, "First confirmed summit of Mount Everest",
                                "Edmund Hillary and Tenzing Norgay reached the highest point on Earth.", "")
                ));
        putMonth(6,
                List.of(
                        new HistoryEvent(1912, Category.BIRTH, "艾伦·图灵诞辰",
                                "计算机科学与人工智能先驱，提出图灵机模型与图灵测试，奠定了现代计算理论基石。", ""),
                        new HistoryEvent(2007, Category.EVENT, "初代智能手机推动触控移动互联浪潮",
                                "多点触控与移动应用生态逐步普及，深刻改变了人类的信息获取与沟通方式。", ""),
                        new HistoryEvent(1903, Category.EVENT, "居里夫妇因放射性研究获学界高度关注",
                                "开创性的放射性元素研究推动了原子物理与现代医学影像技术进步。", "")
                ),
                List.of(
                        new HistoryEvent(1912, Category.BIRTH, "Alan Turing born",
                                "Foundational figure in theoretical computer science and artificial intelligence.", "")
                ));
        putMonth(7,
                List.of(
                        new HistoryEvent(1969, Category.EVENT, "阿波罗 11 号实现人类首次登月",
                                "宇航员踏上月球表面，成为人类航天探索史上最著名的里程碑之一。", ""),
                        new HistoryEvent(1856, Category.BIRTH, "尼古拉·特斯拉诞辰",
                                "交流电系统与电磁工程先驱，为现代电力传输与工业电气化作出卓越贡献。", ""),
                        new HistoryEvent(2012, Category.EVENT, "欧洲核子研究中心宣布发现希格斯玻色子",
                                "补全粒子物理标准模型的关键拼图，验证了质量起源机制。", "")
                ),
                List.of(
                        new HistoryEvent(1969, Category.EVENT, "Apollo 11 lands on the Moon",
                                "Marked humanity's first footsteps on another celestial body.", ""),
                        new HistoryEvent(1856, Category.BIRTH, "Nikola Tesla born",
                                "Pioneered alternating-current electrical engineering and wireless experiments.", "")
                ));
        putMonth(8,
                List.of(
                        new HistoryEvent(1991, Category.EVENT, "Linux 操作系统内核首次公开宣布",
                                "林纳斯·托瓦兹发布开源内核消息，随后发展为全球服务器与 Android 系统的核心基石。", ""),
                        new HistoryEvent(1977, Category.EVENT, "旅行者 2 号星际探测器发射升空",
                                "完成了对木星、土星、天王星与海王星的壮丽飞掠，并继续飞向星际空间。", ""),
                        new HistoryEvent(1991, Category.EVENT, "世界首个公开网站正式上线",
                                "万维网向公众开放访问，彻底重塑了人类知识共享的边界。", "")
                ),
                List.of(
                        new HistoryEvent(1991, Category.EVENT, "Linux kernel announced",
                                "Linus Torvalds shared his hobby operating system project, sparking a global open-source ecosystem.", ""),
                        new HistoryEvent(1977, Category.EVENT, "Voyager 2 launched",
                                "Embarked on the Grand Tour of all four outer giant planets.", "")
                ));
        putMonth(9,
                List.of(
                        new HistoryEvent(2008, Category.EVENT, "Android 1.0 移动操作系统正式发布",
                                "开源移动平台正式登场，逐步成长为全球装机量最大的智能手机操作系统。", ""),
                        new HistoryEvent(1846, Category.EVENT, "天文学家通过数学计算发现海王星",
                                "人类首次仅凭引力摄动计算便精准预言并观测到一颗未知大行星。", ""),
                        new HistoryEvent(1928, Category.EVENT, "亚历山大·弗莱明发现青霉素",
                                "开启了抗生素时代，拯救了无数生命。", "")
                ),
                List.of(
                        new HistoryEvent(2008, Category.EVENT, "Android 1.0 released",
                                "Launched the open-source mobile operating system powering billions of devices.", ""),
                        new HistoryEvent(1846, Category.EVENT, "Discovery of Neptune",
                                "First planet found through mathematical prediction before optical observation.", "")
                ));
        putMonth(10,
                List.of(
                        new HistoryEvent(1957, Category.EVENT, "人类第一颗人造地球卫星“斯普特尼克 1 号”升空",
                                "向地球发回无线电信号，正式开启了人类太空时代。", ""),
                        new HistoryEvent(2003, Category.EVENT, "中国首次载人航天飞行“神舟五号”圆满成功",
                                "杨利伟搭乘飞船绕地飞行 14 圈并安全着陆，圆了中华民族千年飞天梦。", ""),
                        new HistoryEvent(1833, Category.BIRTH, "阿尔弗雷德·诺贝尔诞辰",
                                "瑞典化学家与发明家，依其遗嘱设立的诺贝尔奖至今仍是世界科学文化最高荣誉之一。", "")
                ),
                List.of(
                        new HistoryEvent(1957, Category.EVENT, "Sputnik 1 launched",
                                "Earth's first artificial satellite ushered in the Space Age.", ""),
                        new HistoryEvent(1833, Category.BIRTH, "Alfred Nobel born",
                                "Swedish chemist and inventor whose will established the Nobel Prizes.", "")
                ));
        putMonth(11,
                List.of(
                        new HistoryEvent(1867, Category.BIRTH, "玛丽·居里诞辰",
                                "两度荣获诺贝尔奖的物理学家与化学家，发现了钋和镭元素。", ""),
                        new HistoryEvent(1998, Category.EVENT, "国际空间站首个组件“曙光号”发射入轨",
                                "标志着多国合作建设近地轨道常驻科研平台的伟大工程正式启动。", ""),
                        new HistoryEvent(1971, Category.EVENT, "全球首款商用微处理器 Intel 4004 发布",
                                "将中央处理器集成于单一芯片，直接催生了个人计算机革命。", "")
                ),
                List.of(
                        new HistoryEvent(1867, Category.BIRTH, "Marie Curie born",
                                "Pioneered research on radioactivity and became the first person to win two Nobel Prizes.", ""),
                        new HistoryEvent(1971, Category.EVENT, "Intel 4004 microprocessor released",
                                "The first commercially available single-chip CPU sparked the personal computing era.", "")
                ));
        putMonth(12,
                List.of(
                        new HistoryEvent(1571, Category.BIRTH, "约翰内斯·开普勒诞辰",
                                "德国天文学家，发现行星运动三大定律，揭开了太阳系运行规律的数学之美。", ""),
                        new HistoryEvent(1903, Category.EVENT, "莱特兄弟完成人类首次动力飞行",
                                "“飞行者一号”在北卡罗来纳州成功离地飞行，人类航空纪元由此开启。", ""),
                        new HistoryEvent(1947, Category.EVENT, "贝尔实验室发明第一只点接触晶体管",
                                "奠定了现代半导体芯片与数字信息社会的硬件基石。", ""),
                        new HistoryEvent(2021, Category.EVENT, "詹姆斯·韦布空间望远镜发射升空",
                                "作为迄今最强大的红外空间望远镜，带领人类窥见宇宙黎明时期的星系。", "")
                ),
                List.of(
                        new HistoryEvent(1571, Category.BIRTH, "Johannes Kepler born",
                                "Discovered the three laws of planetary motion that shaped modern astronomy.", ""),
                        new HistoryEvent(1903, Category.EVENT, "First powered airplane flight",
                                "The Wright brothers achieved sustained controlled powered flight at Kitty Hawk.", ""),
                        new HistoryEvent(1947, Category.EVENT, "First transistor demonstrated",
                                "Bell Labs invented the transistor, forming the foundation of modern electronics.", "")
                ));
    }

    private HistoryBuiltInData() {}

    /** 按月、日和语言返回离线精选事迹；若该日无精确收录，则返回当月精选历史里程碑。 */
    @NonNull
    public static List<HistoryEvent> forDate(int month, int day, boolean chinese) {
        int key = month * 100 + day;
        Map<Integer, List<HistoryEvent>> exactMap = chinese ? EXACT_ZH : EXACT_EN;
        List<HistoryEvent> exact = exactMap.get(key);
        if (exact != null && !exact.isEmpty()) {
            return sortedCopy(exact);
        }
        Map<Integer, List<HistoryEvent>> monthMap = chinese ? MONTH_ZH : MONTH_EN;
        List<HistoryEvent> fallback = monthMap.get(month);
        if (fallback != null && !fallback.isEmpty()) {
            return sortedCopy(fallback);
        }
        return Collections.emptyList();
    }

    /** 判断该日期是否拥有内置精确日期条目（便于 UI 区分「当日精选」与「本月精选」）。 */
    public static boolean hasExactDate(int month, int day, boolean chinese) {
        int key = month * 100 + day;
        return (chinese ? EXACT_ZH : EXACT_EN).containsKey(key);
    }

    private static void putExact(int month, int day, List<HistoryEvent> zh, List<HistoryEvent> en) {
        int key = month * 100 + day;
        EXACT_ZH.put(key, zh);
        EXACT_EN.put(key, en);
    }

    private static void putMonth(int month, List<HistoryEvent> zh, List<HistoryEvent> en) {
        MONTH_ZH.put(month, zh);
        MONTH_EN.put(month, en);
    }

    @NonNull
    private static List<HistoryEvent> sortedCopy(@NonNull List<HistoryEvent> source) {
        List<HistoryEvent> copy = new ArrayList<>(source);
        copy.sort(Comparator.comparingInt((HistoryEvent e) -> e.year).reversed());
        return Collections.unmodifiableList(copy);
    }
}
