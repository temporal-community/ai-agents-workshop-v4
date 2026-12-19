# ABOUTME: Sandbox image for "Build AI Agents That Survive Failure (Java)".
# Bakes in: JDK 21, Maven, Python 3.12 + uv, the Temporal CLI, code-server, the
# whole workshop tree, and every Maven and Python dependency both trees need -
# so the first command an attendee runs in the lab is fast rather than a
# five-minute download.
#
# BUILD CONTEXT IS `java/`, NOT THE REPO ROOT.
# The ignore file that keeps target/ and .venv out of the context is
# `java/.dockerignore`; a .dockerignore only applies at the root of the build
# context, which is why it lives there and not next to this file.
#
#   cd java
#   docker build --platform linux/amd64 \
#       -f sandbox/Dockerfile \
#       -t nadvolod/ai-agents-workshop-v4-java-sandbox:latest .
#   docker push nadvolod/ai-agents-workshop-v4-java-sandbox:latest
#   docker buildx imagetools inspect \
#       nadvolod/ai-agents-workshop-v4-java-sandbox:latest --format '{{.Manifest.Digest}}'
#
# Then paste that digest into `instruqt/config.yml`, which pins by digest on
# purpose. `--platform linux/amd64` is not optional: an arm64 image (the default
# on Apple Silicon) fails on Instruqt with an empty container log and no other
# symptom.
#
# The workshop lands at /root/workshop/decouple-agents and stays there. Nothing
# is staged at lab start: /root comes from the image and the sandbox is one
# attendee's for its lifetime.

FROM ubuntu:24.04

ENV DEBIAN_FRONTEND=noninteractive
ENV WORKSHOP=/root/workshop/decouple-agents
ENV PYTHONUNBUFFERED=1
# `uv run` re-resolves the lockfile by default, which would need the network at
# lab start. The venvs below are built from these exact lockfiles, so tell uv to
# trust them and just use the venv.
ENV UV_FROZEN=1
ENV JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
ENV MAVEN_HOME=/opt/maven
ENV PATH="${MAVEN_HOME}/bin:${PATH}"

# ── 1. System packages ────────────────────────────────────────────────────────
# GCP regional mirror: Instruqt sandboxes run in GCP and the default archive is
# noticeably flakier from there. Ubuntu 24.04 lists its sources in deb822
# format; replace that file rather than appending a second source list.
RUN rm -f /etc/apt/sources.list.d/ubuntu.sources \
    && echo "deb http://us-central1.gce.archive.ubuntu.com/ubuntu noble main restricted universe multiverse" > /etc/apt/sources.list \
    && echo "deb http://us-central1.gce.archive.ubuntu.com/ubuntu noble-updates main restricted universe multiverse" >> /etc/apt/sources.list \
    && echo "deb http://security.ubuntu.com/ubuntu noble-security main restricted universe multiverse" >> /etc/apt/sources.list \
    && apt-get update \
    && apt-get install -y --no-install-recommends \
        ca-certificates \
        curl \
        wget \
        git \
        unzip \
        bash-completion \
        procps \
        openjdk-21-jdk-headless \
        python3 \
        python3.12 \
        python3.12-venv \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/* \
    && java -version

# ── 2. Maven ──────────────────────────────────────────────────────────────────
# Ubuntu's packaged Maven trails by a minor version; take the release from
# Apache instead.
ARG MAVEN_VERSION=3.9.16
RUN curl -fsSL "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" \
        | tar -xz -C /opt \
    && ln -s "/opt/apache-maven-${MAVEN_VERSION}" "${MAVEN_HOME}" \
    && mvn -v

# ── 3. uv (for challenge 4's Python Strands Worker) ───────────────────────────
RUN curl -LsSf https://astral.sh/uv/install.sh | env UV_INSTALL_DIR=/usr/local/bin sh \
    && uv --version

# ── 4. Temporal CLI ───────────────────────────────────────────────────────────
# Pinned: 1.10.2 fixes the Temporal UI rendering in Chrome. The tag needs its
# "v" prefix.
ARG TEMPORAL_CLI_VERSION=v1.10.2
RUN curl -fsSL "https://temporal.download/cli/archive/${TEMPORAL_CLI_VERSION}?platform=linux&arch=amd64" \
        | tar -xz -C /usr/local/bin temporal \
    && temporal --version

# ── 5. Workshop source ────────────────────────────────────────────────────────
# Both trees: exercise/ (the attendee's) and solution/ (the reference). One
# editor tab opens the parent directory, so both must be present.
COPY decouple-agents/ /root/workshop/decouple-agents/

# ── 6. Maven dependencies, both trees ─────────────────────────────────────────
# `./run` compiles and builds a classpath on every start; doing both here fills
# ~/.m2 with every dependency and plugin it will ask for, so a lab start never
# downloads anything. Separate layers so a failure names the tree that failed.
#
# The exercise tree compiles with every TODO still open, by design: an
# unfinished TODO is a stub that throws at runtime, never a compile error. If
# this step ever fails on exercise/, that property has been broken - fix the
# code, do not delete this line.
RUN cd "${WORKSHOP}/exercise" \
    && mvn -q -B compile dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
# The solution's tests run a scripted fake model through every challenge, so a
# broken port fails the image build instead of the workshop.
RUN cd "${WORKSHOP}/solution" \
    && mvn -q -B test dependency:build-classpath -Dmdep.outputFile=target/classpath.txt

# ── 7. Python dependencies, both trees ────────────────────────────────────────
# Challenge 4's travel specialist. The attendee does not edit the Python side,
# but both trees get a venv so `uv run python worker.py` is instant in either.
RUN cd "${WORKSHOP}/exercise/python-travel-planner" && uv sync --frozen
RUN cd "${WORKSHOP}/solution/python-travel-planner" && uv sync --frozen

# ── 8. code-server ────────────────────────────────────────────────────────────
# Two of these settings are load-bearing, not preferences:
#
#   security.workspace.trust.enabled: false
#       Without it the workbench tries to render the trust prompt inside the
#       Instruqt tab's iframe and the attendee gets a blank page.
#
#   files.autoSave: afterDelay
#       Every assignment tells the attendee the editor saves as they type. If
#       that is not true they run stale code and blame their own edits.
#
#   search.exclude: **/solution
#       Hides solution/ from Quick Open (Ctrl+P) and Find in Files, so an
#       attendee typing a file name opens the exercise copy, not the answer.
#       solution/ stays in the file tree for anyone who wants it.
#
# No Java language server: it needs over a gigabyte of memory on its own, and
# every TODO is a few lines. `./run` reports a compile error with its file and
# line.
#
# The directory below is the --user-data-dir the track's setup-workshop passes
# explicitly. Keep the two in sync.
RUN curl -fsSL https://code-server.dev/install.sh | sh \
    && mkdir -p /root/.local/share/code-server/User \
    && printf '%s\n' \
       '{' \
       '    "security.workspace.trust.enabled": false,' \
       '    "files.autoSave": "afterDelay",' \
       '    "files.autoSaveDelay": 500,' \
       '    "workbench.colorTheme": "Default Dark+",' \
       '    "workbench.startupEditor": "none",' \
       '    "explorer.compactFolders": true,' \
       '    "files.exclude": { "**/target": true, "**/.venv": true },' \
       '    "search.exclude": { "**/solution": true },' \
       '    "editor.fontSize": 14,' \
       '    "editor.tabSize": 4,' \
       '    "editor.minimap.enabled": false' \
       '}' \
       > /root/.local/share/code-server/User/settings.json

# ── 9. Shell environment ──────────────────────────────────────────────────────
# Every terminal tab is a fresh shell. The track's setup-workshop appends one
# more line here at lab start, sourcing the LLM credentials it mints.
RUN echo '' >> /etc/bash.bashrc \
    && echo '# Workshop environment' >> /etc/bash.bashrc \
    && echo 'export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64' >> /etc/bash.bashrc \
    && echo 'export PATH=/opt/maven/bin:$PATH:/usr/local/bin' >> /etc/bash.bashrc \
    && echo 'export TEMPORAL_ADDRESS="127.0.0.1:7233"' >> /etc/bash.bashrc \
    && echo 'export TEMPORAL_NAMESPACE="default"' >> /etc/bash.bashrc \
    && echo 'export PYTHONUNBUFFERED=1' >> /etc/bash.bashrc \
    && echo 'export UV_FROZEN=1' >> /etc/bash.bashrc \
    && echo '[ -f /usr/share/bash-completion/bash_completion ] && . /usr/share/bash-completion/bash_completion' >> /etc/bash.bashrc

RUN echo '' >> /root/.bashrc \
    && echo '# Source workshop environment' >> /root/.bashrc \
    && echo '[ -f /etc/bash.bashrc ] && . /etc/bash.bashrc' >> /root/.bashrc

WORKDIR /root/workshop/decouple-agents

# Keep PID 1 alive. Without a CMD this image inherits ubuntu's CMD ["/bin/bash"];
# started with no TTY, bash reads EOF on stdin and exits, so the container dies
# with status 0 before the tab proxy can reach any port - while every lifecycle
# script, and `instruqt track test`, still reports success.
CMD ["sleep", "infinity"]
