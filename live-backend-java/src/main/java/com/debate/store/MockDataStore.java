package com.debate.store;

import com.debate.model.*;
import java.util.Map;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MockDataStore {
    private final Map<String, Stream> streams = new ConcurrentHashMap<>();
    private final Map<String, VoteData> votes = new ConcurrentHashMap<>();
    private final Map<String, List<Judge>> judges = new ConcurrentHashMap<>();
    private final Map<String, DebateFlow> debateFlows = new ConcurrentHashMap<>();
    private final Map<String, DebateTopic> debateTopics = new ConcurrentHashMap<>();
    private final Map<String, List<AiContent>> aiContents = new ConcurrentHashMap<>();
    private final Map<String, DebateSettings> debateSettings = new ConcurrentHashMap<>();
    private final Map<String, User> users = new ConcurrentHashMap<>();
    private LiveSchedule liveSchedule = LiveSchedule.builder().isScheduled(false).build();
    private final Statistics statistics = Statistics.builder().totalVotes(1000).totalUsers(2).totalStreams(2).totalLiveDays(1).build();

    public MockDataStore() {
        initializeData();
    }

    private void initializeData() {
        String now = Instant.now().toString();

        // 初始化直播流
        Stream stream1 = Stream.builder()
                .id("stream-001")
                .name("直播间1")
                .type("hls")
                .url("https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8")
                .enabled(true)
                .live(true) // 默认直播已开始，方便测试
                .createdAt(now)
                .updatedAt(now)
                .build();
        streams.put("stream-001", stream1);

        Stream stream2 = Stream.builder()
                .id("stream-002")
                .name("直播间2")
                .type("hls")
                .url("https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8")
                .enabled(false)
                .live(false)
                .createdAt(now)
                .updatedAt(now)
                .build();
        streams.put("stream-002", stream2);

        // 初始化投票数据
        VoteData vote1 = VoteData.builder()
                .leftVotes(600)
                .rightVotes(400)
                .totalVotes(1000)
                .history(new ArrayList<>())
                .build();
        vote1.recalcPercentages();
        votes.put("stream-001", vote1);

        VoteData vote2 = VoteData.builder()
                .leftVotes(500)
                .rightVotes(500)
                .totalVotes(1000)
                .history(new ArrayList<>())
                .build();
        vote2.recalcPercentages();
        votes.put("stream-002", vote2);

        // 初始化评委
        List<Judge> judges1 = new ArrayList<>();
        judges1.add(Judge.builder().id("judge-1").name("张教授").role("主评委")
                .avatar("https://via.placeholder.com/100").leftVotes(60).rightVotes(40).build());
        judges1.add(Judge.builder().id("judge-2").name("李老师").role("嘉宾评委")
                .avatar("https://via.placeholder.com/100").leftVotes(50).rightVotes(50).build());
        judges1.add(Judge.builder().id("judge-3").name("王专家").role("嘉宾评委")
                .avatar("https://via.placeholder.com/100").leftVotes(40).rightVotes(60).build());
        judges.put("stream-001", judges1);

        // 初始化辩论流程
        DebateFlow flow1 = new DebateFlow();
        flow1.getFlow().add(new DebateFlow.FlowSegment(1, "正方发言", 180, "left"));
        flow1.getFlow().add(new DebateFlow.FlowSegment(2, "反方质问", 120, "right"));
        flow1.getFlow().add(new DebateFlow.FlowSegment(3, "正方回应", 120, "left"));
        flow1.getFlow().add(new DebateFlow.FlowSegment(4, "反方陈述", 180, "right"));
        flow1.getFlow().add(new DebateFlow.FlowSegment(5, "自由质辩", 240, "both"));
        flow1.getFlow().add(new DebateFlow.FlowSegment(6, "总结陈词", 120, "both"));
        flow1.setState(DebateFlow.FlowState.builder()
                .currentSegmentIndex(0)
                .timeRemaining(180)
                .running(false)
                .build());
        debateFlows.put("stream-001", flow1);

        // 初始化辩论主题
        DebateTopic topic1 = DebateTopic.builder()
                .id("debate-001")
                .streamId("stream-001")
                .title("如果有一个能一键消除痛苦的按钮，你会按吗？")
                .leftSide("会按")
                .rightSide("不会按")
                .description("这是一个关于痛苦、成长与人性选择的深度辩论")
                .createdAt(now)
                .build();
        debateTopics.put("stream-001", topic1);

        // 初始化AI内容
        List<AiContent> contents1 = new ArrayList<>();
        AiContent content1 = AiContent.builder()
                .id("content-001")
                .streamId("stream-001")
                .speaker("正方")
                .text("消除痛苦是人类的基本诉求")
                .content("消除痛苦是人类的基本诉求")
                .position("left")
                .confidence(0.95)
                .likes(10)
                .timestamp(now)
                .build();
        contents1.add(content1);
        aiContents.put("stream-001", contents1);

        // 初始化辩论设置
        DebateSettings settings = DebateSettings.builder()
                .id("debate-default-001")
                .title("如果有一个能一键消除痛苦的按钮，你会按吗？")
                .description("这是一个关于痛苦、成长与人性选择的深度辩论")
                .leftPosition("会按")
                .rightPosition("不会按")
                .createdAt(now)
                .updatedAt(now)
                .build();
        debateSettings.put("default", settings);

        // 初始化用户
        User user1 = User.builder()
                .id("user-001")
                .nickname("微信用户001")
                .avatar("https://via.placeholder.com/100")
                .status("active")
                .joinTime(now)
                .statistics(Map.of("totalVotes", 5, "totalComments", 0, "totalLikes", 0))
                .build();
        User user2 = User.builder()
                .id("user-002")
                .nickname("微信用户002")
                .avatar("https://via.placeholder.com/100")
                .status("active")
                .joinTime(now)
                .statistics(Map.of("totalVotes", 3, "totalComments", 0, "totalLikes", 0))
                .build();
        users.put("user-001", user1);
        users.put("user-002", user2);

        // 初始化统计
        List<Map<String, Object>> dailyStats = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            dailyStats.add(Map.of(
                    "date", Instant.now().minusSeconds(i * 86400).toString().substring(0, 10),
                    "votes", (int) (Math.random() * 200) + 50,
                    "users", (int) (Math.random() * 20) + 5));
        }
        statistics.setDailyStats(dailyStats);
    }

    // Streams
    public List<Stream> getAllStreams() {
        return new ArrayList<>(streams.values());
    }

    public Stream getStream(String streamId) {
        return streams.get(streamId);
    }

    public Stream createStream(Stream stream) {
        stream.setId(UUID.randomUUID().toString());
        stream.setCreatedAt(Instant.now().toString());
        stream.setUpdatedAt(Instant.now().toString());
        streams.put(stream.getId(), stream);

        // 初始化相关数据
        VoteData voteData = VoteData.builder()
                .leftVotes(500).rightVotes(500).totalVotes(1000)
                .history(new ArrayList<>()).build();
        voteData.recalcPercentages();
        votes.put(stream.getId(), voteData);
        judges.put(stream.getId(), new ArrayList<>());
        debateFlows.put(stream.getId(), new DebateFlow());
        aiContents.put(stream.getId(), new ArrayList<>());

        return stream;
    }

    public Stream updateStream(String streamId, Stream updates) {
        Stream stream = streams.get(streamId);
        if (stream == null)
            return null;

        if (updates.getName() != null)
            stream.setName(updates.getName());
        if (updates.getType() != null)
            stream.setType(updates.getType());
        if (updates.getUrl() != null)
            stream.setUrl(updates.getUrl());
        stream.setEnabled(updates.isEnabled());
        stream.setLive(updates.isLive());
        stream.setUpdatedAt(Instant.now().toString());

        return stream;
    }

    public boolean deleteStream(String streamId) {
        streams.remove(streamId);
        votes.remove(streamId);
        judges.remove(streamId);
        debateFlows.remove(streamId);
        debateTopics.remove(streamId);
        aiContents.remove(streamId);
        return true;
    }

    public Stream toggleStream(String streamId) {
        Stream stream = streams.get(streamId);
        if (stream == null)
            return null;

        stream.setEnabled(!stream.isEnabled());
        stream.setUpdatedAt(Instant.now().toString());
        return stream;
    }

    // Votes
    public VoteData getVotes(String streamId) {
        return votes.getOrDefault(streamId, VoteData.builder()
                .leftVotes(0).rightVotes(0).totalVotes(0)
                .leftPercentage(50).rightPercentage(50)
                .history(new ArrayList<>()).build());
    }

    public VoteData userVote(String streamId, int leftVotes, int rightVotes) {
        VoteData voteData = votes.computeIfAbsent(streamId, k -> VoteData.builder()
                .leftVotes(0).rightVotes(0).totalVotes(0)
                .history(new ArrayList<>()).build());

        voteData.setLeftVotes(voteData.getLeftVotes() + leftVotes);
        voteData.setRightVotes(voteData.getRightVotes() + rightVotes);
        voteData.setTotalVotes(voteData.getTotalVotes() + 10);
        voteData.recalcPercentages();

        // 记录历史
        VoteData.VoteHistory history = new VoteData.VoteHistory(
                voteData.getLeftVotes(),
                voteData.getRightVotes(),
                Instant.now().toString());
        voteData.getHistory().add(history);

        // 限制历史记录长度
        if (voteData.getHistory().size() > 100) {
            voteData.setHistory(new ArrayList<>(
                    voteData.getHistory().subList(voteData.getHistory().size() - 100, voteData.getHistory().size())));
        }

        return voteData;
    }

    public VoteData updateVotes(String streamId, String action, long leftVotes, long rightVotes) {
        VoteData voteData = votes.computeIfAbsent(streamId, k -> VoteData.builder()
                .leftVotes(0).rightVotes(0).totalVotes(0)
                .history(new ArrayList<>()).build());

        if ("set".equals(action)) {
            voteData.setLeftVotes(leftVotes);
            voteData.setRightVotes(rightVotes);
            voteData.setTotalVotes((long) Math.ceil((leftVotes + rightVotes) / 100.0));
        } else if ("add".equals(action)) {
            voteData.setLeftVotes(voteData.getLeftVotes() + leftVotes);
            voteData.setRightVotes(voteData.getRightVotes() + rightVotes);
            voteData.setTotalVotes(voteData.getTotalVotes() + 10);
        }

        voteData.recalcPercentages();
        return voteData;
    }

    public VoteData resetVotes(String streamId, long leftVotes, long rightVotes) {
        VoteData voteData = VoteData.builder()
                .leftVotes(leftVotes)
                .rightVotes(rightVotes)
                .totalVotes(1)
                .history(new ArrayList<>())
                .build();
        voteData.recalcPercentages();
        votes.put(streamId, voteData);
        return voteData;
    }

    // Judges
    public List<Judge> getJudges(String streamId) {
        return judges.getOrDefault(streamId, new ArrayList<>());
    }

    public List<Judge> saveJudges(String streamId, List<Judge> judgeList) {
        judges.put(streamId, judgeList);
        return judgeList;
    }

    // Debate Flow
    public DebateFlow getDebateFlow(String streamId) {
        return debateFlows.getOrDefault(streamId, new DebateFlow());
    }

    public DebateFlow saveDebateFlow(String streamId, List<DebateFlow.FlowSegment> flow) {
        DebateFlow debateFlow = debateFlows.computeIfAbsent(streamId, k -> new DebateFlow());
        debateFlow.setFlow(flow);
        return debateFlow;
    }

    public DebateFlow updateDebateFlowState(String streamId, String action, Integer segmentIndex) {
        DebateFlow flow = debateFlows.get(streamId);
        if (flow == null)
            return null;

        DebateFlow.FlowState state = flow.getState();

        switch (action) {
            case "start":
                state.setCurrentSegmentIndex(segmentIndex != null ? segmentIndex : 0);
                state.setRunning(true);
                state.setStartTime(System.currentTimeMillis());
                if (state.getCurrentSegmentIndex() < flow.getFlow().size()) {
                    state.setTimeRemaining(flow.getFlow().get(state.getCurrentSegmentIndex()).getDuration());
                }
                break;
            case "pause":
                state.setRunning(false);
                break;
            case "resume":
                state.setRunning(true);
                state.setStartTime(System.currentTimeMillis());
                break;
            case "reset":
                state.setCurrentSegmentIndex(0);
                state.setTimeRemaining(flow.getFlow().isEmpty() ? 0 : flow.getFlow().get(0).getDuration());
                state.setRunning(false);
                state.setStartTime(null);
                break;
            case "next":
                if (state.getCurrentSegmentIndex() < flow.getFlow().size() - 1) {
                    state.setCurrentSegmentIndex(state.getCurrentSegmentIndex() + 1);
                    state.setTimeRemaining(flow.getFlow().get(state.getCurrentSegmentIndex()).getDuration());
                }
                break;
            case "prev":
                if (state.getCurrentSegmentIndex() > 0) {
                    state.setCurrentSegmentIndex(state.getCurrentSegmentIndex() - 1);
                    state.setTimeRemaining(flow.getFlow().get(state.getCurrentSegmentIndex()).getDuration());
                }
                break;
        }

        return flow;
    }

    // Debate Topic
    public DebateTopic getDebateTopic(String streamId) {
        return debateTopics.get(streamId);
    }

    public DebateTopic saveDebateTopic(String streamId, DebateTopic topic) {
        debateTopics.put(streamId, topic);
        return topic;
    }

    // AI Content
    public List<AiContent> getAiContents(String streamId) {
        return aiContents.getOrDefault(streamId, new ArrayList<>());
    }

    public AiContent addAiContent(String streamId, AiContent content) {
        List<AiContent> contents = aiContents.computeIfAbsent(streamId, k -> new ArrayList<>());
        content.setId(UUID.randomUUID().toString());
        content.setTimestamp(Instant.now().toString());
        content.setLikes(0);
        content.setComments(new ArrayList<>());
        contents.add(content);
        return content;
    }

    // DebateSettings
    public DebateSettings getDebateSettings() {
        return debateSettings.getOrDefault("default", DebateSettings.builder()
                .id("debate-default-001")
                .title("")
                .description("")
                .leftPosition("")
                .rightPosition("")
                .build());
    }

    public DebateSettings updateDebateSettings(Map<String, Object> updates) {
        DebateSettings settings = debateSettings.computeIfAbsent("default", k -> DebateSettings.builder()
                .id("debate-default-001").build());
        if (updates.containsKey("title")) settings.setTitle((String) updates.get("title"));
        if (updates.containsKey("description")) settings.setDescription((String) updates.get("description"));
        if (updates.containsKey("leftPosition")) settings.setLeftPosition((String) updates.get("leftPosition"));
        if (updates.containsKey("rightPosition")) settings.setRightPosition((String) updates.get("rightPosition"));
        if (updates.containsKey("leftSide")) settings.setLeftPosition((String) updates.get("leftSide"));
        if (updates.containsKey("rightSide")) settings.setRightPosition((String) updates.get("rightSide"));
        settings.setUpdatedAt(Instant.now().toString());
        return settings;
    }

    // Users
    public List<User> getAllUsers() {
        return new ArrayList<>(users.values());
    }

    public User getUserById(String userId) {
        return users.get(userId);
    }

    public User createOrUpdateUser(Map<String, Object> userData) {
        String id = (String) userData.getOrDefault("id", UUID.randomUUID().toString());
        User user = users.computeIfAbsent(id, k -> User.builder().id(id).joinTime(Instant.now().toString()).build());
        if (userData.containsKey("nickName")) user.setNickname((String) userData.get("nickName"));
        if (userData.containsKey("nickname")) user.setNickname((String) userData.get("nickname"));
        if (userData.containsKey("avatarUrl")) user.setAvatar((String) userData.get("avatarUrl"));
        if (userData.containsKey("avatar")) user.setAvatar((String) userData.get("avatar"));
        user.setStatus("active");
        return user;
    }

    // LiveSchedule
    public LiveSchedule getLiveSchedule() {
        return liveSchedule;
    }

    public LiveSchedule updateLiveSchedule(Map<String, Object> data) {
        if (data.containsKey("isScheduled")) liveSchedule.setScheduled((Boolean) data.get("isScheduled"));
        if (data.containsKey("scheduledStartTime")) liveSchedule.setScheduledStartTime((String) data.get("scheduledStartTime"));
        if (data.containsKey("scheduledEndTime")) liveSchedule.setScheduledEndTime((String) data.get("scheduledEndTime"));
        if (data.containsKey("streamId")) liveSchedule.setStreamId((String) data.get("streamId"));
        return liveSchedule;
    }

    public void clearLiveSchedule() {
        liveSchedule = LiveSchedule.builder().isScheduled(false).build();
    }

    // Statistics
    public Statistics getStatistics() {
        statistics.setTotalVotes(votes.values().stream().mapToLong(VoteData::getTotalVotes).sum());
        statistics.setTotalUsers(users.size());
        statistics.setTotalStreams(streams.size());
        return statistics;
    }

    public void incrementVotes(long count) {
        statistics.setTotalVotes(statistics.getTotalVotes() + count);
    }
}
