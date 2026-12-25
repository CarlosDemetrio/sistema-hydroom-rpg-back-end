#!/usr/bin/perl
# Fila dos testes: ordem de chegada, com o trabalho curto na frente.
# O longo (suite, montagem) entra como se tivesse chegado 8 min depois: so passa na frente dele
# o curto que chegar nesses 8 min. Assim ninguem espera para sempre.
# A vez em si e a mesma trava (flock) do lockf antigo: copias antigas do um-teste.sh em outras
# worktrees continuam valendo, e nunca rodam dois ao mesmo tempo.
# Uso: fila.pl <trava> <segundos> <comando...>  |  fila.pl <trava> --ver
use strict; use warnings;
use Fcntl qw(:flock); use Time::HiRes qw(time sleep); use Cwd qw(getcwd); use File::Basename qw(dirname basename);

my ($trava, $max, @cmd) = @ARGV;
my $dir = "$trava.fila";
my $ATRASO_LONGO = $ENV{FILA_ATRASO_LONGO} // 480;
mkdir $dir, 0700;
$| = 1;

sub curto {
  my $c = "@_";
  return 1 if $c =~ /ng(\.js)? build|npm run build/ && $c !~ /\b(vitest|test)\b/;   # montar as telas leva segundos
  return 0 if $c =~ /\b(package|verify|install|build)\b|--changed|--coverage/;
  if ($c =~ /-Dtest=(\S+)/) { my %n = map { s/\$.*//r => 1 } split /,/, $1; return keys(%n) <= 10 && !grep /\*/, keys %n; }
  my $n = () = $c =~ /\.spec\.ts\b/g;
  return $n <= 10 if $n;
  return @_ <= 13 if $c =~ /testar\.sh --agora/;
  return $c =~ /\b(tsc|ngc|eslint|lint-alterados|test-compile|compile)\b/ && $c !~ /\b(vitest|test)\b/ ? 1 : 0;
}
sub ler { open(my $f, '<', $_[0]) or return ''; local $/; my $t = <$f>; return $t // ''; }
sub tempo { my $s = int($_[0]); return $s < 60 ? "$s s" : sprintf("%d min %02d s", $s / 60, $s % 60); }

# Quem espera segura a trava da propria senha; senha sem dono e de processo que morreu.
sub vivas {
  my ($minha) = @_;
  opendir(my $d, $dir) or die "fila: $dir: $!\n";
  my @s = sort grep { /^\d/ } readdir $d;
  closedir $d;
  return grep {
    my $ok = 1;
    if ($_ ne ($minha // '') && open(my $f, '<', "$dir/$_")) {
      if (flock($f, LOCK_SH | LOCK_NB)) { unlink "$dir/$_"; $ok = 0; }
    } elsif ($_ ne ($minha // '')) { $ok = 0; }
    $ok;
  } @s;
}
sub rodando {
  my ($pid, $ini, $desc) = split /\t/, ler("$dir/rodando"), 3;
  return 'rodando: sem informacao (copia antiga do script ou nada)' unless $pid && kill 0, $pid;
  chomp $desc;
  return "rodando ha " . tempo(time - $ini) . ": $desc";
}

if (($max // '') eq '--ver') {
  print rodando(), "\n";
  my $i = 0;
  for (vivas()) { my ($che, $tipo, $desc) = split /\t/, ler("$dir/$_"), 3; next unless $desc; chomp $desc;
    printf "%d. %s, espera ha %s: %s\n", ++$i, $tipo, tempo(time - $che), $desc; }
  print "ninguem esperando\n" unless $i;
  exit 0;
}
die "uso: fila.pl <trava> <segundos> <comando...>\n" unless @cmd;

my $chegou = time;
my $tipo = curto(@cmd) ? 'curto' : 'longo';
(my $desc = basename(getcwd()) . ': ' . substr("@cmd", 0, 160)) =~ s/\s+/ /g;
# FILA_ATRASO vale para qualquer tipo; negativo passa na frente. Só o Orquestrador usa, para publicar.
my $minha = sprintf('%014.3f-%d', $chegou + ($ENV{FILA_ATRASO} // ($tipo eq 'longo' ? $ATRASO_LONGO : 0)), $$);
# Aparece na fila ja travada: grava com outro nome e so depois troca.
open(my $senha, '>', "$dir/.$minha") or die "fila: $dir: $!\n";
flock($senha, LOCK_EX) or die "fila: $!\n";
print {$senha} "$chegou\t$tipo\t$desc\n"; $senha->flush;
rename "$dir/.$minha", "$dir/$minha" or die "fila: $!\n";

my $filho;
$SIG{$_} = sub { if ($filho) { kill 'TERM', $filho; waitpid($filho, 0); unlink "$dir/rodando"; } unlink "$dir/$minha"; exit 130; }
  for qw(INT TERM HUP);

open(my $vez, '>>', $trava) or die "fila: $trava: $!\n";
my $avisou = 0;
while (1) {
  my @v = vivas($minha);
  my ($pos) = grep { $v[$_] eq $minha } 0 .. $#v;
  if ($pos == 0) {
    last if flock($vez, LOCK_EX | LOCK_NB);
    print STDERR "fila: voce e o proximo; ", rodando(), "\n";
    # Espera parado, sem repetir a tentativa: quem repete perde o lugar para as copias antigas.
    flock($vez, LOCK_EX) or next;
    @v = vivas($minha);
    last if $v[0] eq $minha;
    flock($vez, LOCK_UN);   # chegou um curto na frente enquanto esperava
    sleep 0.5; next;
  }
  if (time - $avisou >= 60) {
    printf STDERR "fila: %do de %d (%s), esperando ha %s; %s\n", $pos + 1, scalar @v, $tipo, tempo(time - $chegou), rodando();
    $avisou = time;
  }
  sleep 1;
}
my $ini = time;
if (open(my $r, '>', "$dir/rodando")) { print {$r} "$$\t$ini\t$desc\n"; close $r; }
unlink "$dir/$minha"; close $senha;
print STDERR 'fila: comecou depois de ', tempo($ini - $chegou), "\n" if $ini - $chegou >= 2;

# O filho nao herda a trava (perl fecha no exec): processo esquecido nao prende a fila.
$filho = fork() // die "fila: $!\n";
if (!$filho) { $SIG{$_} = 'DEFAULT' for qw(INT TERM HUP); exec '/usr/bin/perl', dirname(__FILE__) . '/limite.pl', $max, @cmd or die "fila: $!\n"; }
waitpid($filho, 0);
my $cod = ($? & 127) ? 128 + ($? & 127) : $? >> 8;
unlink "$dir/rodando";
if (open(my $h, '>>', "$dir/historico.tsv")) {
  my @t = localtime; printf {$h} "%04d-%02d-%02d %02d:%02d:%02d\t%s\tespera=%d\tdurou=%d\tcod=%d\t%s\n",
    $t[5] + 1900, $t[4] + 1, @t[3, 2, 1, 0], $tipo, $ini - $chegou, time - $ini, $cod, $desc;
}
exit $cod;
