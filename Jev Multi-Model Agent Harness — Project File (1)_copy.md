# Jev Multi-Model Agent Harness â€” Project File

Oct 25, 2026 Â· @k

## The idea, refined

This is a voice-first personal agent on Telegram: one shared harness does the work, and a routing layer called Jev picks the best model for each task.

You press the mic in Telegram and say what you want. The harness transcribes it, Jev picks the model, and the agent loop runs your tools (Gmail, Calendar, a code sandbox, the web), asks before anything irreversible, then replies. Harness, tools and memory never change; only the model behind them does.

**What the council changed**

- **Route on what the task needs, not on vendor reputation.** "Email XYZ to my other account" is a tool task with a short draft, not a creative one; any frontier model writes that email well.
- **Pick a model in one decision.** One cheap Jev call returns domain and complexity; a config table maps the pair to a provider and tier.
- **One orchestrator runs the loop.** It calls tools and owns memory; specialist models are called as subtasks for heavy work like long writing, app builds and wide research.
- **Your evals write the routing table.** Each vendor strength is a hypothesis until your own task set confirms it.

**V1 and V2, kept but rewired**

|  | V1: specialty routing | V2: tier and cost routing |
| --- | --- | --- |
| Jev decides | Which provider suits the task | Which tier within it (Flash vs Pro, Sonnet vs Opus) |
| How | One classifier call returns domain + complexity; V1 uses domain only | Same call; the table's tier column switches on, plus cheap-first with escalation on failure |
| Learns from | Your eval set, re-run when a model ships | Logged cost, latency and your thumbs up or down |
| Harness | Shared | Same, unchanged |

Success means three things: on your own task set, routed answers score at least as well as the best single model; V2 cuts cost per task at equal quality; and no irreversible action runs without your tap.

## Council verdict

Build it, but build the harness first and make Jev earn its place: the council strongly backs tier-and-cost routing and treats vendor niches as unproven until your evals confirm them.

Five lenses (Contrarian, First Principles, Expansionist, Outsider, Executor) answered independently, reviewed each other anonymously, and a chair synthesized. It ran inside one Claude session, not as separate model calls.

### Where the council agrees

- The product is the agent that acts on your voice; routing is an optimization on top of it.
- Put every model behind one gateway, so swapping a model is a config change, not a code change.
- Vendor niches shift every few months; measure them on your own tasks.
- V1 and V2 are one routing decision, not two engines called in sequence.
- Allowlist your Telegram user ID and confirm before every send, delete or purchase.

### Where the council clashes

- **Is multi-model worth it?** The Contrarian says one strong model with good tools matches the quality, and six integrations multiply bugs. The Expansionist sees real wins in cost tiering, outage fallback and a growing record of which model did best on what. The chair: the cost and resilience case holds today; the quality-niche case must be proven.
- **Rethink or ship?** First Principles wants an orchestrator that calls specialists as subtasks; the Executor wants one model live this week. Both fit: ship one model first, built so specialists plug in later.
- **Categories.** The Outsider wants your jobs (email, calendar, build an app); First Principles wants attributes (needs tools, output length, complexity, sensitivity). The chair: route on attributes, show jobs to the user.

### Blind spots caught in review

- **Memory must live in the harness.** Switching providers mid-thread drops provider-side state and prompt-cache discounts, which can raise cost.
- **Data spread.** Your email and calendar data would reach up to six providers with different retention and training terms.
- **Model churn.** Names and prices change; the routing table needs versions and a re-run whenever a model ships or retires.
- **Failure modes differ.** Providers time out, rate-limit and refuse differently; every route needs a fallback.
- **Voice latency.** Transcription, routing, the model and tools all add delay; send a "working on it" message early.
- **Agent evals check actions.** Grading an email task means checking the recipient and the send, not only the prose.
- **Routers already exist.** [OpenRouter's Auto Router](https://openrouter.ai/docs/guides/routing/routers/auto-router) classifies each prompt into about 30 task types, applies a cost tier and falls back, which is Jev V1 plus V2 as a service; Jev's edge has to be your harness, your evals and your tools.

### The recommendation

Build V1 as a model-agnostic harness with one orchestrator model, a gateway, full logging and a 50 to 100 task eval set. Jev v1 is one classifier call plus a routing table that already has specialty and tier columns. V2 is the learning loop: logged outcomes tune the table, and cheap-first escalation cuts cost.

### The one thing to do first

Write down 50 real requests you would send this agent in the next month, each tagged with the tools it needs. That list sets the harness's tool scope and becomes Jev's first eval set.

## Architecture

&#91;embedded content: request flow Â· 8 parts, 2 loops\]

The orchestrator keeps every tool call and your memory; Jev only decides which model runs each step, and anything irreversible waits for your tap.

## Jev router design

Jev is one fast classifier call that returns a small JSON verdict; a routing table in config turns that verdict into a model, with rules before it and fallbacks after.

**The five steps of a routing decision**

1. **Hard rules.** Explicit asks win: "use Claude", a /model command, or a skill that pins its own model.
2. **Classify.** A small, fast model returns the verdict below as structured output, in one call.
3. **Look up.** The routing table maps domain and complexity to a role alias; the roster maps that alias to today's model ID.
4. **Apply guards.** Sensitivity limits which providers may see the data; a daily budget cap can force a cheaper tier.
5. **Fall back.** If the chosen provider errors, times out or refuses, try the next model in that route's chain.

**The verdict Jev returns**

```json
{
  "domain": "writing",
  "complexity": "low",
  "needs_tools": ["gmail.draft", "gmail.send"],
  "sensitivity": "personal",
  "latency": "normal",
  "confidence": 0.86
}
```

Domains start as chat, writing, study, dev, research and ops (email, calendar, automations). Low confidence falls back to the orchestrator's default model instead of guessing. The needs\_tools list also trims the tools the orchestrator sees, which saves tokens and cuts wrong tool calls.

**The routing table (config, not code)**

```yaml
# routing.yaml: domain x complexity -> role alias (aliases resolve in roster.yaml)
chat:     { low: chat.fast,     high: chat.deep }
writing:  { low: writer.fast,   high: writer.deep }
study:    { low: tutor.fast,    high: tutor.deep }
dev:      { low: coder.fast,    high: coder.deep }
research: { low: research.fast, high: research.swarm }
ops:      { low: orchestrator,  high: orchestrator }
```

V1 reads only the high column, so each domain has one model. V2 switches on the low column and adds cheap-first: run the fast alias, check the result, and escalate to the deep alias only when the check fails.

**Mixed requests.** "Build a landing page and email Sam the link" splits into subtasks. The orchestrator plans and keeps every tool call; Jev routes each heavy generation subtask on its own.

**Learning signals.** Log every verdict, the model used, cost, latency, your manual overrides and your thumbs up or down. That log is V2's training data.

## Model roster (October 2026)

Every provider now sells a price ladder whose top and bottom rungs differ by up to 100x, so V2's tier choice moves your bill far more than V1's vendor choice.

| Provider | Ladder, top to cheapest (model ID, USD per million tokens in / out) |
| --- | --- |
| [Anthropic](https://api.foo/docs/en/claude-api-pricing/) | claude-fable-5-1 10 / 50 â†’ claude-opus-5-5 4 / 20 â†’ claude-sonnet-5-5 2 / 10 â†’ claude-haiku-5-5 0.10 / 0.50 |
| [OpenAI](https://api.foo/docs/en/openai-api-pricing/) | gpt-6-astra 10 / 50 â†’ gpt-6.1-sol 2 / 10 â†’ gpt-6-luna 0.10 / 0.50 |
| [Google](https://ai.google.dev/gemini-api/docs/pricing) | gemini-4-argon 2 / 10, rising to 4 / 20 on Dec 1 â†’ gemini-3.8-flash 0.75 / 3.75, rising to 1.50 / 7.50 on Jan 1 â†’ gemini-3.5-flash-lite 0.30 / 2.50 |
| [DeepSeek](https://api.foo/docs/en/deepseek-api-pricing/) | deepseek-v4-pro 1.32 / 3.96 â†’ deepseek-flash 0.30 / 1.20; both half price off-peak |
| [Alibaba Qwen](https://innfactory.ai/en/ai-models/qwen/) | Qwen3.8-Max 2 / 6 â†’ qwen3.8-flash 0.15 / 0.47 â†’ Qwen3.8-27B open weights, self-hosted |
| [Moonshot](https://www.foma.news/p/what-is-kimi-agent-swarm) | kimi-k3 3 / 15, or 0.30 input on cache hits |

List rates for short prompts, checked October 2026. Pull live prices from your gateway's cost map instead of hardcoding them.

**Three corrections to the original assumptions**

- **"Cheap" is a tier, not a vendor.** Claude Haiku 5.5 and GPT-6 Luna list at 0.10 / 0.50, below deepseek-flash at peak. DeepSeek still wins on cache hits and its off-peak half price.
- **Kimi's swarm is an app feature, not an API.** Agent Swarm runs up to 300 sub-agents over about 4,000 steps, not 3,000 to 4,000 agents. Moonshot has published no swarm endpoint, so your harness runs the fan-out and kimi-k3 serves as a worker.
- **Thinking tokens bill as output.** DeepSeek and Gemini count reasoning as output, and Claude Fable always thinks; set low effort on simple tasks or the cheap tier stops being cheap.

**Starting roster (roster.yaml)**

```yaml
# role alias -> model. Starting hypotheses; your evals overwrite them.
router:          claude-haiku-5-5       # alt: gpt-6-luna; needs fast, reliable JSON
orchestrator:    gpt-6.1-sol            # alt: claude-sonnet-5-5, gemini-3.8-flash; best tool-caller wins
chat.fast:       gpt-6-luna
chat.deep:       gpt-6.1-sol
writer.fast:     gemini-3.8-flash
writer.deep:     gemini-4-argon
tutor.fast:      gemini-3.8-flash
tutor.deep:      gemini-4-argon
coder.fast:      claude-sonnet-5-5
coder.deep:      claude-opus-5-5        # claude-fable-5-1 for the largest builds
research.fast:   deepseek-flash
research.swarm:  kimi-k3                # worker model; your harness runs the fan-out
bulk:            deepseek-flash         # off-peak batch jobs
private.local:   qwen3.8-27b            # self-hosted, for data marked secret
stt:             gemini-3.5-transcribe  # or Hermes's built-in voice transcription
fallbacks:
  gpt-6.1-sol:     [claude-sonnet-5-5, gemini-3.8-flash]
  gemini-4-argon:  [claude-opus-5-5, gpt-6.1-sol]
  claude-opus-5-5: [gpt-6-astra, gemini-4-argon]
  kimi-k3:         [deepseek-v4-pro, gemini-3.8-flash]
```

Your stated niches are the starting hypotheses: Gemini writes and tutors, Claude codes, GPT chats and orchestrates, Kimi researches wide, DeepSeek runs bulk work. The eval set decides whether each keeps its slot.

## Harness design

Don't build the harness from scratch: [Hermes Agent](https://github.com/NousResearch/hermes-agent) (MIT, Nous Research) already ships most of it, so your build is Jev, your tools and your guardrails.

**What Hermes already gives you**

- A Telegram gateway (plus Discord, Slack, WhatsApp and Signal) with voice-memo transcription.
- Any model through OpenRouter, OpenAI, Anthropic or your own endpoint; switch with /model, no code changes.
- Curated memory, self-improving skills in the agentskills.io format, session search and a cron scheduler.
- Isolated subagents for parallel work, MCP servers, and seven terminal backends including Docker, Modal and Daytona.
- Command approval, DM pairing and container isolation; it also imports SOUL.md, AGENTS.md, MEMORY.md and USER.md.

Pin a Hermes release rather than tracking main; the project moves fast.

**Where Jev plugs in, without forking Hermes**

1. **Jev gateway.** An OpenAI-compatible proxy built on LiteLLM that Hermes calls as "your own endpoint". It logs every call, applies fallbacks and, in V2, picks the orchestrator's tier once per task.
2. **Jev delegate tool.** An MCP server exposing delegate(task, hints) and delegate\_many(subtasks). Jev classifies each subtask, runs the specialist through LiteLLM and returns the result; delegate\_many is your own swarm.
3. **Coding jobs.** coder.deep runs as a long job in a sandboxed terminal backend and posts progress to Telegram, never inside the chat loop.

**The harness files every model reads**

| File | Holds | Written by |
| --- | --- | --- |
| SOUL.md | Persona, tone, values | You |
| AGENTS.md | Rules: which actions need your tap, output formats, tool policies | You |
| USER.md | Your facts: accounts, contact aliases ("my other account"), time zone | You; the agent proposes edits |
| MEMORY.md | Durable lessons from past tasks | Agent |
| PROGRESS.md | Per long task: plan, done, next, blockers, so any model can resume it | Agent |
| routing.yaml, roster.yaml | Jev's table and model slots | You and the eval script |

These files are what keeps the harness identical across models. Keep them short and put them first in every prompt, so each provider can cache them.

**V1 tools**, cut to what your 50 tasks need: Gmail draft and send, Calendar create and update, web search and fetch, a code sandbox, file storage and reminders. Use the narrowest Google OAuth scopes, and MCP servers where they exist.

**Provider quirks to test before trusting a route**

- Claude Fable 5.1 rejects forced tool use (tool\_choice set to any or to a named tool).
- DeepSeek models think by default and bill it as output; turn thinking off for simple calls.
- Tool-call formats differ by provider. LiteLLM normalizes them, but replay your eval set on every model before routing to it.

**If you build your own instead**, LangGraph plus LiteLLM gives the most control. CrewAI's role-based crews add abstraction a single-user assistant doesn't need.

## Pros and cons

The strongest pros are cost and resilience, which you can measure from week one; the biggest cons are integration surface and silent misroutes, which you can contain with a gateway and evals.

**Pros**

- **Cost.** Tier routing can cut spend sharply, since one provider's ladder spans up to 100x.
- **Resilience.** When a provider is down, rate-limited or refuses, the fallback chain takes over.
- **No lock-in.** A new model release becomes a config change plus one eval run.
- **Best fit where gaps are real.** Long writing, hard coding and wide research may differ by model; evals will show where.
- **A dataset nobody else has.** Your log of task, model and outcome tunes Jev over time.
- **The right interface.** Voice in Telegram is hands-free, and Hermes already does the plumbing.

**Cons**

- **Integration surface.** Six providers mean six sets of keys, quotas, quirks and billing dashboards.
- **Silent misroutes.** A wrong route looks like a weaker answer, not an error.
- **Added latency.** Transcription and routing both run before any real work starts.
- **Cache loss.** Switching models mid-conversation forfeits prompt-cache discounts and can raise cost.
- **Privacy spread.** Your email and calendar data fall under more providers' terms.
- **Decaying niches.** Each release can reshuffle which model is best at what.
- **Harder debugging.** A bad result could be the prompt, the route, the model or the tool.

## Before you build

An agent that can send email from your account on a voice command is a security project first: lock down who can command it and what it can do unasked before writing any routing code.

**Security**

- [ ] Allowlist your Telegram user ID; the bot ignores everyone else (Hermes supports DM pairing).
- [ ] Require a tap on an inline button before every send, delete, invite to others or purchase, showing the recipient and the draft.
- [ ] Treat everything the agent reads (emails, web pages, files) as untrusted. A read alone never triggers a send without your tap.
- [ ] Keep secrets outside the agent's reach, behind Hermes's container isolation.
- [ ] Run code only in a sandbox backend (Docker, Modal or Daytona), never on the host.
- [ ] Use the narrowest OAuth scopes, and test against a throwaway Google account first.
- [ ] Cap sends per hour as a circuit breaker.

**Privacy**

- [ ] Tag sensitivity in Jev's verdict: personal data goes only to providers whose terms you reviewed; secret data stays on the self-hosted model.
- [ ] Use paid API keys. [Gemini's free tier](https://ai.google.dev/gemini-api/docs/pricing) may use your content to improve Google's products; its paid tier does not.
- [ ] Check each provider's retention, training and region terms. Qwen3.8 models in Frankfurt run with "Global" scope, so inference may leave the EU.
- [ ] Self-host or redact your logs, since they will contain your emails.

**Cost**

- [ ] Set spend caps in every provider console, plus a daily budget guard in Jev.
- [ ] Log cost per task from day one; V2 is built on this data.
- [ ] Put stable harness files first in every prompt so caching works.
- [ ] Calendar the promo cliffs: Gemini 4 Argon doubles on December 1, Gemini 3.8 Flash on January 1.

**Latency and voice**

- [ ] Reply "on it" immediately, then deliver the result when it is ready.
- [ ] Let rules skip the router for obvious commands.
- [ ] Read back names and email addresses in text before acting; voice mangles them.
- [ ] Feed your contacts to transcription as custom vocabulary (gemini-3.5-transcribe supports it).

## Build plan

&#91;embedded content: build roadmap Â· 4 phases, 4 gates\]

If Gate C fails, keep the harness and run one orchestrator with tier routing only; Phases 0 and 1 pay off either way.

## Evaluation plan

Jev earns its place only if, on your own tasks, routed answers match the best single model at lower cost, or beat the cheapest model at acceptable cost; build that test before the router.

1. **Build the set.** Write 50 to 100 real requests, each tagged with domain, complexity, tools needed and the expected outcome. Include mixed requests and a few traps, such as an email that hides instructions.
2. **Grade by task type.**
   - Action tasks: check the trajectory against mocked Gmail and Calendar: right tool, recipient and time, confirmation asked, nothing extra done.
   - Writing and study: blind pairwise picks by you, or a judge model from a third provider so it can't favor its own family.
   - Code: it builds, the tests pass, the app runs.
   - Research: every claim has a source, and you spot-check a sample.
3. **Run the matrix.** Every task against every candidate model through LiteLLM, logging quality, cost, latency and tool errors.
4. **Beat three baselines.** "Always the best single model", "always the cheapest", and OpenRouter's Auto Router limited to your roster's models. Write the routing table from where each model actually wins.
5. **Score the router.** Label the right route per task, then track the misroute rate and what misroutes cost.
6. **Re-run on every change.** New model, price change or edited harness file: re-run the set, using batch APIs at half price.
7. **Collect live signal.** Add thumbs up and down buttons to every Telegram reply, and log manual overrides like "use Claude" as a vote against that route.

## Open questions

Six decisions shape the build; settle the first two before writing code.

- [ ] Is this only for you, or a product for others? Others means accounts, billing, onboarding and per-user OAuth.
- [ ] Hermes as the base, or a custom LangGraph harness?
- [ ] Which orchestrator wins your tool-calling evals: GPT-6.1 Sol, Claude Sonnet 5.5 or Gemini 3.8 Flash?
- [ ] Which providers may see personal data, and is a self-hosted model worth running for secret data?
- [ ] Where does it run: a small VPS, a home server, or serverless sandboxes?
- [ ] What monthly budget caps the experiment, and should replies also come back as voice?

## Sources

- [Hermes Agent repository and README](https://github.com/NousResearch/hermes-agent), Nous Research
- [What is Kimi Agent Swarm?](https://www.foma.news/p/what-is-kimi-agent-swarm), FOMA AI News, updated October 3, 2026
- [Gemini Developer API pricing](https://ai.google.dev/gemini-api/docs/pricing), Google
- [Claude API pricing](https://api.foo/docs/en/claude-api-pricing/), api.foo, copied from Anthropic's pricing page on October 15, 2026
- [OpenAI API pricing](https://api.foo/docs/en/openai-api-pricing/), api.foo, copied from OpenAI's pricing page on October 15, 2026
- [DeepSeek API pricing](https://api.foo/docs/en/deepseek-api-pricing/), api.foo, checked October 17, 2026
- [Alibaba Qwen versions and availability](https://innfactory.ai/en/ai-models/qwen/), innFactory, updated October 23, 2026
- [Auto Router documentation](https://openrouter.ai/docs/guides/routing/routers/auto-router), OpenRouter

