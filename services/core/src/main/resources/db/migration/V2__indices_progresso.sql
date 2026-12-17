create index progress_state_idx on progress_event(user_id, kind, ref, created_at desc);
create index resume_user_updated_idx on resume(user_id, updated_at desc);
