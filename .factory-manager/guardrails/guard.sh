#!/usr/bin/env bash
# Factory Manager guard hook (ADR-0024): judges one Claude Code tool call against the station's access list.
#   bash guard.sh file|bash   with the hook JSON on stdin: an Edit/Write/NotebookEdit target, or what a Bash command writes
# Exit 0 allows; exit 2 denies with one line on stderr. Without FM_ACCESS_LIST everything is allowed. The list holds
# `allow <glob>` and `deny <glob>` lines: the first match wins, no match denies. The repo root is two folders up.
set -f
if [[ -z ${FM_ACCESS_LIST:-} ]]; then cat >/dev/null 2>&1; exit 0; fi
input=$(cat)
TAIL=" Don't work around the guard. If this file must change, raise a maintenance request."; STATION=${FM_STATION:-unknown}
win=0; case $(uname -s 2>/dev/null) in MINGW* | MSYS* | CYGWIN*) win=1; shopt -s nocasematch ;; esac
deny() { printf '%s%s\n' "$1" "$TAIL" >&2; exit 2; }
# jstr KEY: the decoded value of the first JSON string "KEY": "..." in the input.
jstr() {
  local re='"'"$1"'"[[:space:]]*:[[:space:]]*"(([^"\\]|\\.)*)"' v
  [[ $input =~ $re ]] || return 1
  v=${BASH_REMATCH[1]//\\\"/\"}; printf '%b' "${v//\\\//\/}"
}
DRIVE='^(/cygdrive)?/([A-Za-z])(/.*)?$'; ABS='^[A-Za-z]:'; REDIR='^[12&]?>>?(.*)$'; FD='^&[0-9]+$'
# norm PATH BASE: PATH made absolute from BASE, with . and .. resolved; D:\x, D:/x and /d/x read alike on Windows.
norm() {
  local p=$1 lead= seg out=() IFS=/
  if ((win)); then p=${p//\\//}; [[ $p =~ $DRIVE ]] && p=${BASH_REMATCH[2]}:${BASH_REMATCH[3]}; fi
  [[ $p == /* || $p =~ $ABS ]] || p=$2/$p
  [[ $p == /* ]] && lead=/
  for seg in $p; do
    case $seg in '' | .) ;; ..) ((${#out[@]})) && out=("${out[@]:0:${#out[@]}-1}") ;; *) out+=("$seg") ;; esac
  done
  printf '%s' "$lead${out[*]}"
}
# rel ABS: ABS relative to the repo root; fails when ABS is outside it.
rel() { [[ $1 == "$root"/* ]] || return 1; printf '%s' "${1:${#root}+1}"; }
# g2re GLOB: its regex: ** any depth (also none), dir/** also dir, * one segment, ? one character, the rest literal.
g2re() {
  local g=${1//\\//} r= i=0 c
  while [[ $g == ./* || $g == /* ]]; do g=${g#./}; g=${g#/}; done
  while ((i < ${#g})); do
    c=${g:i:1}; ((i++))
    if [[ $c == / && $((i + 2)) -eq ${#g} && ${g:i:2} == '**' ]]; then r+='(/.*)?'; ((i += 2))
    elif [[ $c == '*' && ${g:i:1} == '*' ]]; then
      if [[ ${g:i+1:1} == / ]]; then r+='(.*/)?'; ((i += 2)); else r+='.*'; ((i++)); fi
    else case $c in '*') r+='[^/]*' ;; '?') r+='[^/]' ;; [A-Za-z0-9/_-]) r+=$c ;; '^') r+='\^' ;; *) r+="[$c]" ;; esac; fi
  done
  printf '%s' "^$r\$"
}
here=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." 2>/dev/null && { pwd -W 2>/dev/null || pwd; }) ||
  deny "The repo root above the guard script can't be found."
root=$(norm "$here" /); L=$FM_ACCESS_LIST
[[ -f $L && -r $L ]] || deny "The access list $L is missing or can't be read."
listp=$(norm "$L" "$root"); EFF=(); RE=()
while IFS= read -r line || [[ -n $line ]]; do
  read -r eff glob <<<"${line%$'\r'}"
  [[ -z $eff || $eff == \#* ]] && continue
  [[ ($eff == allow || $eff == deny) && -n $glob ]] || deny "The access list $L has a line that is not a rule: $line."
  EFF+=("$eff"); RE+=("$(g2re "$glob")")
done <"$L"
allowed() { local i; for i in "${!RE[@]}"; do [[ $1 =~ ${RE[i]} ]] && { [[ ${EFF[i]} == allow ]]; return; }; done; return 1; }
cwd=$(jstr cwd) && base=$(norm "$cwd" "$root") || base=$root
if [[ ${1:-} == file ]]; then
  p=$(jstr file_path) || p=$(jstr notebook_path) || deny "The hook input names no file_path or notebook_path."
  [[ -n $p ]] || deny "The hook input's path is empty, so it can't be resolved."
  r=$(rel "$(norm "$p" "$base")") || deny "$p is outside the repo."
  allowed "$r" || deny "$r is denied by the access list of the $STATION station."
  exit 0
fi
[[ ${1:-} == bash ]] || deny "The guard has no mode '${1:-}': use file or bash."
cmd=$(jstr command) || deny "The hook input names no command."
# check WORD: deny the command when WORD, from the segment's folder $b, names the access list or a path it denies.
check() {
  local a r; [[ -z $1 || $1 == -* || $1 == /dev/null || $1 =~ $FD ]] && return 0; a=$(norm "$1" "$b")
  [[ $a == "$listp" ]] && deny "This command would change $1: denied by the access list of the $STATION station."
  r=$(rel "$a") || return 0; git -C "$root" check-ignore -q -- "$r" 2>/dev/null && return 0
  allowed "$r" || deny "This command would change $r: denied by the access list of the $STATION station."
}
# segment WORD...: check one segment's redirect targets and its command's write targets; a cd moves $b onwards.
segment() { local a=() c w t s=0 e=0 dd=0 ip=0 last=
  while (($#)); do
    if [[ $1 =~ $REDIR ]]; then t=${BASH_REMATCH[1]}; [[ -z $t ]] && shift && t=${1:-}; check "$t"; else a+=("$1"); fi; shift
  done
  set -- "${a[@]}"; c=${1:-}; shift; case $c in
    cd) if [[ -z ${1:-} || $1 == - ]]; then b=$base; else b=$(norm "$1" "$b"); fi ;;
    tee | rm | mv | touch | truncate)
      while (($#)); do { [[ $c == t[or]* && $1 == -[srdt] ]] && shift; } || check "$1"; shift; done ;;
    cp) for w; do [[ $w == -* ]] || last=$w; done; check "$last" ;;
    sed | perl) for w; do [[ $w == -i* || $w == --in-place* ]] && ip=1; done
      ((ip)) && for w; do if [[ $w == -e || $w == --expression ]]; then e=1; elif [[ $w == -* ]]; then :
        elif ((e || !s)); then s=1; e=0; else check "$w"; fi; done ;;
    git) case ${1:-} in checkout) for w; do ((dd)) && check "$w"; [[ $w == -- ]] && dd=1; done ;;
        restore | rm) shift; for w; do check "$w"; done ;; esac ;;
  esac; return 0
}
# Words split on whitespace (a quoted string is one word); && || ; | outside quotes end a segment.
b=$base; args=(); w=; inw=0; q=; cmd+=' ;'
for ((i = 0; i < ${#cmd}; i++)); do
  c=${cmd:i:1}; two=${cmd:i:2}; if [[ -n $q ]]; then if [[ $c == "$q" ]]; then q=; else w+=$c; fi
  elif [[ $c == [\"\'] ]]; then q=$c; inw=1
  elif [[ $c == [[:space:]\;\|] || $two == '&&' ]]; then ((inw)) && args+=("$w"); w=; inw=0
    [[ $c == [[:space:]] ]] || { segment "${args[@]}"; args=(); [[ $two == '&&' || $two == '||' ]] && ((i++)); }
  else w+=$c; inw=1; fi
done
exit 0
