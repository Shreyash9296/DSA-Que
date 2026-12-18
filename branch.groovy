import jenkins.model.Jenkins
import com.cloudbees.plugins.credentials.CredentialsProvider
import com.cloudbees.plugins.credentials.common.StandardUsernamePasswordCredentials

// ---------- EDIT THESE 4 ----------
def repo    = 'https://alm-github.systems.uk.hsbc/GPS-PayMod/checker-approved-rules-scripts.git'
def credId  = 'REPLACE_WITH_GIT_CREDENTIAL_ID'   // same cred the existing job uses to checkout this repo
def jobPath = 'hsbc-823873-PAYMENTS-GPS-API/Enrichment_Service/Maker_Checker_DB_Pipelines/REPLACE_NEW_JOB_NAME'
def prefix  = 'feature/'                          // mirrors branchFilter in the template; '' = all branches
// ----------------------------------

// Job context so folder-level credentials are visible too
def ctx  = Jenkins.get().getItemByFullName(jobPath)
def cred = CredentialsProvider.lookupCredentials(StandardUsernamePasswordCredentials, ctx, null, null).find { it.id == credId }
if (!cred) return ['ERROR: credential not found']
// If your cred is a PAT stored as "Secret text": use StringCredentials and auth = "x-access-token:${cred.secret.plainText}"

// Pass the secret via env (not on the command line) so it doesn't show in process lists
def auth = "${cred.username}:${cred.password.plainText}".bytes.encodeBase64().toString()
def pb = new ProcessBuilder('git', 'ls-remote', '--heads', repo)
pb.environment().putAll([
    GIT_TERMINAL_PROMPT: '0',
    GIT_CONFIG_COUNT   : '1',
    GIT_CONFIG_KEY_0   : 'http.extraHeader',
    GIT_CONFIG_VALUE_0 : "Authorization: Basic ${auth}".toString()
])
pb.redirectErrorStream(true)
def out = pb.start().text

def branches = out.readLines()
    .findAll { it.contains('refs/heads/') }
    .collect { it.split('refs/heads/', 2)[1].trim() }
    .findAll { it.startsWith(prefix) }
    .sort()

return branches ?: ['ERROR: no branches found']
