from pathlib import Path

ROOT = Path(__file__).resolve().parent
OUT = ROOT / 'src/org/trillionnium/hepta/local'

def replace(s, old, new, count=1):
    assert s.count(old) == count, (old, s.count(old))
    return s.replace(old, new)

s = (ROOT / 'original/GeneralAppAutoSelection.java').read_text()
s = replace(s, '/** One local model proposal over a real user-10 launcher catalogue. A proposal\n * grants no Android action; the chosen installation still passes the existing\n', '/** Resolve a unique explicit owner App clause, otherwise obtain one local model\n * proposal over the real user-10 launcher catalogue. Neither grants an Android\n * action; the chosen installation still passes the existing\n')
s = replace(s, 'static final String PROMPT_SCHEMA="hepta.general-app-selection-prompt.v2";', 'static final String PROMPT_SCHEMA="hepta.general-app-selection-prompt.v2";\n    static final String EXPLICIT_SCHEMA="hepta.general-app-explicit-selection.v1";\n    static final String EXPLICIT_RULE="exact_leading_app_clause.v1";')
s = replace(s, 'private boolean grammarClaimed,decisionConsumed;', 'private boolean grammarClaimed,decisionConsumed,explicitChecked,explicitDecision;\n        private Entry decisionEntry;')
s = replace(s, '''        synchronized void claimGrammar(TaskAuthorization.Frame frame){
            if(grammarClaimed||frame==null||!frame.belongsTo(gate)||!task.equals(frame.taskId)
                    ||!ownerSha256.equals(frame.authorization.instructionSha256)||!frame.allows("open")
                    ||frame.authorization.requireFindAppBeforeOpen)
                throw new IllegalStateException("自动选择仅属于当前完整任务，不能替代要求的查找工具。");
            grammarClaimed=true;
        }
''', '''        private void requireSelectionFrame(TaskAuthorization.Frame frame){
            if(frame==null||!frame.belongsTo(gate)||!task.equals(frame.taskId)
                    ||!ownerSha256.equals(frame.authorization.instructionSha256)||!frame.allows("open")
                    ||frame.authorization.requireFindAppBeforeOpen)
                throw new IllegalStateException("应用选择仅属于当前完整任务，不能替代要求的查找工具。");
        }
        synchronized void claimGrammar(TaskAuthorization.Frame frame){
            requireSelectionFrame(frame);
            if(grammarClaimed||decisionConsumed)throw new IllegalStateException("应用选择不能重复或改变来源。");
            grammarClaimed=true;
        }
        /** This is instruction parsing, never a model proposal. A bare one-row
         * catalogue is insufficient. Duplicate names/packages/components keep
         * the original model path; no first-match or fuzzy choice is made. */
        synchronized Entry consumeExplicit(TaskAuthorization.Frame frame){
            requireSelectionFrame(frame);
            if(explicitChecked||grammarClaimed||decisionConsumed)
                throw new IllegalStateException("明确应用解析不能重用或替代已发出的模型选择。");
            explicitChecked=true;
            if(!"explicit_app_prefix".equals(promptCatalogue.scope)||promptCatalogue.candidateIds.size()!=1)return null;
            Entry chosen=null;String id=promptCatalogue.candidateIds.get(0);
            for(Entry entry:entries)if(entry.id.equals(id))chosen=entry;
            if(chosen==null||!(namesAtStart(owner,chosen.label)||namesAtStart(owner,chosen.packageName)))
                throw new IllegalStateException("明确应用解析与完整原始目录不一致。");
            decisionConsumed=true;explicitDecision=true;decisionEntry=chosen;return chosen;
        }
        synchronized void requireDecisionSource(Entry chosen,boolean hasModelResponse){
            if(!decisionConsumed||chosen==null||chosen!=decisionEntry||explicitDecision==hasModelResponse)
                throw new IllegalStateException("应用选择来源与同一原始决定不一致。");
        }
''')
s = replace(s, '''            return chosen;
        }
        GeneralAppPreferences.Selection resolve(Context context,Entry chosen)throws Exception{
            if(!decisionConsumed||chosen==null||!entries.contains(chosen))throw new IllegalArgumentException("原始模型应用选择缺失。");
''', '''            decisionEntry=chosen;return chosen;
        }
        GeneralAppPreferences.Selection resolve(Context context,Entry chosen)throws Exception{
            if(!decisionConsumed||chosen==null||chosen!=decisionEntry||!entries.contains(chosen))throw new IllegalArgumentException("原始应用选择缺失。");
''')
s = replace(s, 'throw new IllegalStateException("模型所选应用的实际安装身份已变化，任务未开始。");', 'throw new IllegalStateException("所选应用的实际安装身份已变化，任务未开始。");')
(OUT / 'GeneralAppAutoSelection.java').write_text(s)

s = (ROOT / 'original/GeneralAppSession.java').read_text()
s = replace(s, '输入任务后，本机模型会选择工作资料应用并在独立后台空间操作；也可明确手选应用。', '输入任务后，将解析明确的应用名称，或由本机模型选择工作资料应用；本机模型在独立后台空间操作。')
s = replace(s, '正在读取工作资料应用，准备本机模型选择……', '正在读取工作资料应用，解析本次指令的目标……')
s = replace(s, '任务 · 本机模型选择工作资料应用\\n任务 ', '任务 · 按指令选择工作资料应用\\n任务 ')
s = replace(s, '''                    if(selected!=null||automaticOffer==null||automaticCandidate==null||routingModelEvidence==null)
                        throw new IllegalStateException("原本机模型的唯一应用选择尚未完成。");
                    selected=automaticOffer.resolve(session.app,automaticCandidate);''', '''                    if(selected!=null||automaticOffer==null||automaticCandidate==null)
                        throw new IllegalStateException("原任务的唯一应用选择尚未完成。");
                    automaticOffer.requireDecisionSource(automaticCandidate,routingModelEvidence!=null);
                    selected=automaticOffer.resolve(session.app,automaticCandidate);''')
s = replace(s, '''            DecisionGrammar grammar=DecisionGrammar.createGeneralAppSelection(automaticOffer,gate.frame());''', '''            automaticCandidate=automaticOffer.consumeExplicit(gate.frame());
            if(automaticCandidate!=null){
                session.state(this,"已解析指令明确指定的应用，正在核验当前安装……");
                recheckCatalogue();requireCurrent();
                JSONObject explicit=new JSONObject().put("schema",GeneralAppAutoSelection.EXPLICIT_SCHEMA)
                        .put("task_id",task).put("owner_sha256",intent.ownerSha256).put("selection_id",automaticOffer.id)
                        .put("catalogue_sha256",automaticOffer.catalogueSha256).put("candidate_id",automaticCandidate.id)
                        .put("selection_wire",selected.choice.wire()).put("target_sha256",selected.target.sha256)
                        .put("selected_user",10).put("selection_source","deterministic_explicit_target")
                        .put("matching_rule",GeneralAppAutoSelection.EXPLICIT_RULE).put("matching_candidate_count",1)
                        .put("model_or_screen_selected_target",false).put("manual_preference_changed",false)
                        .put("personal_or_physical_fallback",false).put("external_model_used",false).put("grants_action_authority",false);
                MobiMindPrivateFiles.writeNew(new File(routingDirectory,"EXPLICIT.json"),explicit.toString().getBytes(StandardCharsets.UTF_8));
                automaticSelectionEvidence=explicit;return;
            }
            DecisionGrammar grammar=DecisionGrammar.createGeneralAppSelection(automaticOffer,gate.frame());''')
(OUT / 'GeneralAppSession.java').write_text(s)
