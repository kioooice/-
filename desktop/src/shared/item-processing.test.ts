import { describe, expect, it } from "vitest";
import {
  assessItemProcessing,
  buildOutputDraft,
  getInboxPriority,
  getTodayPriority,
  hasSavedOutput,
  isLowValuePending,
  matchesInboxFilter,
} from "./item-processing";
import type { Item } from "./types";

function createItem(overrides: Partial<Item> = {}): Item {
  return {
    id: 1,
    boxId: 1,
    kind: "text",
    title: "待加工信息",
    content: "一段素材",
    sourceUrl: "",
    sourcePath: "",
    bundleCount: 0,
    sortOrder: 0,
    createdAt: "2026-06-01T00:00:00.000Z",
    updatedAt: "2026-06-01T00:00:00.000Z",
    trigger: "",
    problem: "",
    transformDirection: "",
    judgment: "",
    nextAction: "",
    processingStatus: "inbox",
    ...overrides,
  };
}

describe("item-processing", () => {
  it("assesses processing completeness from the core fields", () => {
    expect(assessItemProcessing(createItem()).completeness).toBe("unprocessed");
    expect(
      assessItemProcessing(
        createItem({
          problem: "这条信息能解决什么问题",
          transformDirection: "article",
        })
      ).completeness
    ).toBe("partial");
    expect(
      assessItemProcessing(
        createItem({
          problem: "这条信息能解决什么问题",
          transformDirection: "article",
          judgment: "值得展开",
          nextAction: "先写一个开头",
        })
      ).completeness
    ).toBe("processed");
  });

  it("marks stale incomplete inbox items as low-value pending", () => {
    const now = new Date("2026-06-12T00:00:00.000Z");

    expect(isLowValuePending(createItem(), now)).toBe(true);
    expect(
      isLowValuePending(
        createItem({
          createdAt: "2026-06-10T00:00:00.000Z",
        }),
        now
      )
    ).toBe(false);
    expect(
      isLowValuePending(
        createItem({
          processingStatus: "processing",
        }),
        now
      )
    ).toBe(false);
    expect(
      isLowValuePending(
        createItem({
          problem: "文章要回答什么",
          transformDirection: "article",
          judgment: "值得写",
          nextAction: "先写一个提纲",
        }),
        now
      )
    ).toBe(false);
  });

  it("builds reusable output drafts from the transform direction", () => {
    const draft = buildOutputDraft(
      createItem({
        title: "AI 观察",
        trigger: "今天又看到一次",
        problem: "文章该怎么起笔",
        transformDirection: "article",
        judgment: "先用一个明确判断开场",
        nextAction: "先写标题和第一段",
      })
    );

    expect(draft).toContain("# AI 观察 文章草稿");
    expect(draft).toContain("## 核心观点");
    expect(draft).toContain("## 可展开段落");
    expect(draft).toContain("## 下一步写作动作");
  });

  it("sorts low-value inbox items ahead of other processing states", () => {
    const now = new Date("2026-06-12T00:00:00.000Z");

    expect(getInboxPriority(createItem(), now)).toBe(0);
    expect(
      getInboxPriority(
        createItem({
          problem: "整理成文章",
          transformDirection: "article",
          judgment: "值得写",
          nextAction: "先写提纲",
        }),
        now
      )
    ).toBe(2);
    expect(
      getInboxPriority(
        createItem({
          processingStatus: "processing",
        }),
        now
      )
    ).toBe(3);
  });

  it("matches inbox filters from processing state and completeness", () => {
    const now = new Date("2026-06-12T00:00:00.000Z");
    const lowValueItem = createItem();
    const outputItem = createItem({
      processingStatus: "output",
      outputDraft: "# 已输出",
      outputType: "article",
    });

    expect(matchesInboxFilter(lowValueItem, "lowValue", now)).toBe(true);
    expect(matchesInboxFilter(lowValueItem, "unfinished", now)).toBe(true);
    expect(matchesInboxFilter(outputItem, "output", now)).toBe(true);
    expect(matchesInboxFilter(outputItem, "savedOutput", now)).toBe(true);
    expect(matchesInboxFilter(outputItem, "unfinished", now)).toBe(false);
  });

  it("detects saved output and prioritizes items for today", () => {
    const now = new Date("2026-06-12T00:00:00.000Z");

    expect(
      hasSavedOutput(
        createItem({
          outputDraft: "# 已保存",
        })
      )
    ).toBe(true);
    expect(
      getTodayPriority(
        createItem({
          processingStatus: "processing",
        }),
        now
      )
    ).toBe(1);
    expect(
      getTodayPriority(
        createItem({
          processingStatus: "output",
          outputDraft: "# 已保存",
        }),
        now
      )
    ).toBe(6);
  });
});
