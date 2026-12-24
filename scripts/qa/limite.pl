#!/usr/bin/perl
# Roda um comando com limite de tempo. O "ng build" (tambem por "npm run build") as vezes termina e nao encerra:
# quando ele anuncia "Output location:", espera 5 s e encerra o que sobrou, com codigo 0;
# quando anuncia "bundle generation failed", faz o mesmo com codigo 1.
# Uso: limite.pl <segundos> <comando...>
use strict; use warnings;
my $max = shift @ARGV;
my $ng = "@ARGV" =~ /\bng(?:\.js)?["']?\s+build\b|\bnpm run build\b/ && "@ARGV" !~ /--watch/;
pipe(my $r, my $w) or die $! if $ng;
my $pid = fork() // die "nao executou: $!\n";
if (!$pid) {
  setpgrp(0, 0);
  if ($ng) { close $r; open(STDOUT, '>&', $w) or die $!; open(STDERR, '>&', $w) or die $!; close $w; }
  exec @ARGV or die "nao executou: $!\n";
}
my $matar = sub { kill 'TERM', -$pid; sleep 2; kill 'KILL', -$pid; };
$SIG{$_} = sub { $matar->(); exit 130 } for qw(INT TERM HUP);
my $pronto = 0; my $falhou = 0;
$SIG{ALRM} = sub {
  $matar->();
  exit 1 if $falhou;
  exit 0 if $pronto;
  print STDERR "encerrado: passou de $max s\n"; exit 124;
};
alarm $max;
if ($ng) {
  close $w; $| = 1;
  while (my $l = <$r>) { print $l; 
    if ($l =~ /Output location:/) { $pronto = 1; alarm 5; }
    if ($l =~ /bundle generation failed/) { $falhou = 1; alarm 5; }
  }
}
waitpid($pid, 0);
exit(($? & 127) ? 128 + ($? & 127) : $? >> 8);
