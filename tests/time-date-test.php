<?php
// Regression test: src/time-date.php must run on a clean checkout, from any working directory.
// Run: php tests/time-date-test.php   (exit code 0 = pass, 1 = fail)

$root = dirname(__DIR__);
$script = $root . '/src/time-date.php';
$failures = 0;

foreach ([$root, $root . '/src', sys_get_temp_dir()] as $cwd) {
    $cmd = escapeshellarg(PHP_BINARY) . ' -d display_errors=stderr -d log_errors=0 ' . escapeshellarg($script);
    $proc = proc_open($cmd, [1 => ['pipe', 'w'], 2 => ['pipe', 'w']], $pipes, $cwd);
    $stdout = stream_get_contents($pipes[1]);
    $stderr = stream_get_contents($pipes[2]);
    $exit = proc_close($proc);

    $ok = $exit === 0
        && preg_match('/^Time in Amsterdam: \d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/m', $stdout)
        && preg_match('/^Time in Moscow: \d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/m', $stdout);

    if ($ok) {
        echo "PASS  cwd=$cwd\n";
    } else {
        $failures++;
        echo "FAIL  cwd=$cwd exit=$exit\n  stdout: " . trim($stdout) . "\n  stderr: " . trim($stderr) . "\n";
    }
}

exit($failures === 0 ? 0 : 1);
