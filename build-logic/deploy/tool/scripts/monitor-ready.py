#!/usr/bin/env python3
"""Is monitoring over the restart? monitor-ready.py <backend|ai|web> <switch epoch>

Reads two Prometheus answers from stdin, one per line: targets and alert rules. Exit 0 when ready,
else prints what is still waited for and exits 1. Read only.
"""
import datetime
import json
import re
import sys

# Scrape jobs that probe what each part restarts (the AI workers are not scraped).
JOBS = {'backend': {'backend', 'readiness', 'public'}, 'web': {'public'}, 'ai': set()}
# Alerts a restart alone can raise. Any other alert is left to smoke.sh.
ALERTS = {'MonitoringTargetDown', 'BackendNotReady', 'PublicAddressFailing', 'ConsumerMissing'}
SCRAPE_SECONDS = 15


def epoch(text):
    date, zone = re.match(r'([0-9T:-]{19})(?:[.][0-9]+)?(Z|[+-][0-9:]{5})', text).groups()
    return datetime.datetime.fromisoformat(date + ('+00:00' if zone == 'Z' else zone)).timestamp()


def waiting(part, since, targets, rules):
    mine = [t for t in targets if t['labels']['job'] in JOBS[part]]
    missing = JOBS[part] - {t['labels']['job'] for t in mine}
    if missing:
        return 'chưa thấy target ' + ', '.join(sorted(missing))
    down = sorted({t['labels']['job'] for t in mine if t['health'] != 'up'})
    if down:
        return 'target chưa up: ' + ', '.join(down)
    if any(epoch(t['lastScrape']) <= since for t in mine):
        return 'chưa có lần đo mới sau khi chuyển'
    # Alerts are only current once the rules ran over samples taken after the switch.
    if not rules or any(epoch(g['lastEvaluation']) <= since + SCRAPE_SECONDS for g in rules):
        return 'cảnh báo chưa được tính lại'
    active = sorted({r['name'] for g in rules for r in g['rules']
                     if r['name'] in ALERTS and r['state'] != 'inactive'})
    return 'cảnh báo ' + ', '.join(active) if active else None


def main():
    part, since = sys.argv[1], float(sys.argv[2])
    try:
        targets, rules = (json.loads(line)['data'] for line in sys.stdin if line.strip())
        reason = waiting(part, since, targets['activeTargets'], rules['groups'])
    except (ValueError, KeyError, AttributeError):
        reason = 'Prometheus không trả lời'
    if reason:
        print(reason)
        sys.exit(1)


main()
